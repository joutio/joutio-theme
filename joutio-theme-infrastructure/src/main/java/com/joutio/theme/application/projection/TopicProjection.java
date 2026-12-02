package com.joutio.theme.application.projection;

import com.joutio.game.domain.event.GameEvent;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.application.service.FollowedTopicsService;
import com.joutio.theme.application.service.TopicCountersService;
import com.joutio.theme.application.service.TopicTeamService;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.event.TopicFollowEvent;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.Topic;
import com.joutio.theme.domain.model.TopicDetails;
import com.joutio.theme.domain.model.TopicResponse;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.port.out.TopicFollowerRefRepositoryPort;
import com.joutio.theme.domain.port.out.TopicPlayedGameRefRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import com.joutio.theme.domain.query.TopicQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Read model des sujets : la ligne {@code topic_entry}, l'équipe ({@code topic_team_member}) et les compteurs
 * (abonnés, questions par statut, parties).
 *
 * <p>Chaque événement de {@code TopicAggregate} écrit sa séquence ({@code version}) et émet le {@link TopicResponse}
 * entier au commit ; l'équipe part par {@link TopicTeamService}, les compteurs par {@link TopicCountersService}. Les
 * compteurs sont <b>recalculés</b> depuis leur source (abonnés, parties connues, questions par statut) : rejouable sans
 * dérive.</p>
 */
@Component
@ProcessingGroup("theme-projection")
public class TopicProjection {

    private final TopicRepositoryPort topics;
    private final TopicTeamRepositoryPort teams;
    private final TopicFollowerRefRepositoryPort followers;
    private final TopicPlayedGameRefRepositoryPort games;
    private final QuestionRepositoryPort questions;
    private final TopicTeamService teamResources;
    private final TopicCountersService counters;
    private final FollowedTopicsService followedTopics;
    private final QueryUpdateEmitter emitter;

    public TopicProjection(TopicRepositoryPort topics, TopicTeamRepositoryPort teams,
                           TopicFollowerRefRepositoryPort followers, TopicPlayedGameRefRepositoryPort games,
                           QuestionRepositoryPort questions, TopicTeamService teamResources,
                           TopicCountersService counters, FollowedTopicsService followedTopics,
                           QueryUpdateEmitter emitter) {
        this.followedTopics = followedTopics;
        this.topics = topics;
        this.teams = teams;
        this.followers = followers;
        this.games = games;
        this.questions = questions;
        this.teamResources = teamResources;
        this.counters = counters;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicCreatedEvent event, @SequenceNumber long sequence) {
        Topic topic = withDetails(Topic.builder(), event.details())
                .topicId(event.topicId())
                .status(TopicStatus.DRAFT)
                .creatorId(event.creatorId())
                .updatedBy(event.creatorId())
                .followersCounter(0)
                // Une partie peut avoir été consommée avant son sujet (flux distincts) : rattrapage à la création.
                .gamesCounter(games.countByTopicId(event.topicId()))
                .questionsCounter(countQuestions(event.topicId()))
                .createdAt(event.createdAt())
                .updatedAt(event.createdAt())
                .questionsChangedAt(event.createdAt())
                .version(sequence)
                .build();
        topics.save(topic);
        publish(topic, event.createdAt());
        teamResources.memberSet(event.topicId(), event.creatorId(), TopicTeamRole.CREATOR, sequence,
                event.createdAt());
        counters.statsChanged(event.topicId(), event.createdAt());
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicEditedEvent event, @SequenceNumber long sequence) {
        update(event.topicId(), sequence, event.requestedBy(), event.editedAt(),
                builder -> withDetails(builder, event.details()));
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicStatusChangedEvent event, @SequenceNumber long sequence) {
        boolean published = event.status() == TopicStatus.PUBLISHED;
        update(event.topicId(), sequence, event.requestedBy(), event.changedAt(), builder -> {
            builder.status(event.status())
                    .closed(event.closed())
                    .closedReason(event.closed() ? event.reason() : null);
            if (published) {
                // Une publication fait remonter le sujet dans « Fraîchement mis à jour ».
                builder.questionsChangedAt(event.changedAt());
            }
            return builder;
        });
    }

    /** Supprime la ligne du sujet ; questions, compteurs et abonnés suivent en cascade. */
    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicDeletedEvent event) {
        Set<String> members = Set.copyOf(teams.members(event.topicId()).keySet());
        members.forEach(userId -> teams.removeMember(event.topicId(), userId));
        topics.deleteById(event.topicId());
        teamResources.deleted(event.topicId(), members, event.deletedAt());
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicMemberSetEvent event, @SequenceNumber long sequence) {
        teams.setMember(event.topicId(), event.userId(), event.role());
        touch(event.topicId(), sequence, event.requestedBy(), event.occurredAt());
        teamResources.memberSet(event.topicId(), event.userId(), event.role(), sequence, event.occurredAt());
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicMemberRemovedEvent event, @SequenceNumber long sequence) {
        teams.removeMember(event.topicId(), event.userId());
        touch(event.topicId(), sequence, event.requestedBy(), event.occurredAt());
        teamResources.memberRemoved(event.topicId(), event.userId(), sequence, event.occurredAt());
    }

    // Un suivi change le compteur d'abonnés mais pas `updatedAt`, réservé aux changements de contenu.
    @EventHandler
    @Transactional
    public void on(TopicFollowEvent.TopicFollowedEvent event) {
        followers.add(event.topicId(), event.userId(), event.followedAt());
        refreshFollowers(event.topicId(), event.followedAt());
        followedTopics.added(event.userId(), event.topicId(), event.followedAt());
    }

    @EventHandler
    @Transactional
    public void on(TopicFollowEvent.TopicUnfollowedEvent event) {
        followers.remove(event.topicId(), event.userId());
        refreshFollowers(event.topicId(), event.unfollowedAt());
        followedTopics.removed(event.userId(), event.topicId(), event.unfollowedAt());
    }

    /**
     * Compteur communautaire : toutes les parties créées sur le sujet, bots compris, datées pour le tri « En ce
     * moment » (tris « Les plus joués » et {@code TRENDING}).
     */
    @EventHandler
    @Transactional
    public void on(GameEvent.GameCreatedEvent event) {
        if (event.gameId() == null || event.topicId() == null) {
            return;
        }
        games.record(event.gameId(), event.topicId(), event.createdAt());
        topics.findById(event.topicId()).ifPresent(topic -> {
            topics.save(topic.toBuilder().gamesCounter(games.countByTopicId(event.topicId())).build());
            counters.statsChanged(event.topicId(), event.createdAt());
        });
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionCreatedEvent event) {
        refreshQuestions(event.topicId(), event.createdAt());
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionStatusChangedEvent event) {
        refreshQuestions(event.topicId(), event.changedAt());
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionDeletedEvent event) {
        refreshQuestions(event.topicId(), event.deletedAt());
    }

    /** Une édition de question change `updatedAt`, pas `questionsChangedAt` : le contenu jouable est le même. */
    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionEditedEvent event) {
        topics.findById(event.topicId())
                .ifPresent(topic -> topics.save(topic.toBuilder().updatedAt(event.editedAt()).build()));
    }

    private void update(String topicId, long sequence, String updatedBy, Instant at,
                        UnaryOperator<Topic.TopicBuilder> change) {
        topics.findById(topicId).ifPresent(topic -> {
            Topic next = change.apply(topic.toBuilder()).updatedBy(updatedBy).updatedAt(at).version(sequence).build();
            topics.save(next);
            publish(next, at);
        });
    }

    /** Seule la version avance : l'événement ne change rien du {@link TopicResponse}. */
    private void touch(String topicId, long sequence, String updatedBy, Instant at) {
        topics.findById(topicId).ifPresent(topic ->
                topics.save(topic.toBuilder().updatedBy(updatedBy).updatedAt(at).version(sequence).build()));
    }

    private void publish(Topic topic, Instant at) {
        emitter.emit(TopicQuery.GetTopicQuery.class, query -> query.topicId().equals(topic.topicId()),
                TopicResponse.of(topic));
    }

    private void refreshFollowers(String topicId, Instant at) {
        topics.findById(topicId).ifPresent(topic -> {
            topics.save(topic.toBuilder().followersCounter(followers.countByTopicId(topicId)).build());
            counters.statsChanged(topicId, at);
        });
    }

    private void refreshQuestions(String topicId, Instant at) {
        Map<QuestionStatus, Integer> counts = countQuestions(topicId);
        topics.findById(topicId).ifPresent(topic -> {
            Topic.TopicBuilder builder = topic.toBuilder().questionsCounter(counts).updatedAt(at);
            // Seul un ajout ou un retrait de question jouable fait remonter le sujet dans « Fraîchement mis à jour ».
            if (approved(topic.questionsCounter()) != approved(counts)) {
                builder.questionsChangedAt(at);
            }
            topics.save(builder.build());
            counters.statsChanged(topicId, at);
        });
    }

    private Map<QuestionStatus, Integer> countQuestions(String topicId) {
        Map<QuestionStatus, Integer> counts = new EnumMap<>(QuestionStatus.class);
        for (QuestionStatus status : QuestionStatus.values()) {
            counts.put(status, questions.countByTopicIdAndStatus(topicId, status));
        }
        return counts;
    }

    private static int approved(Map<QuestionStatus, Integer> counts) {
        return counts == null ? 0 : counts.getOrDefault(QuestionStatus.APPROVED, 0);
    }

    private static Topic.TopicBuilder withDetails(Topic.TopicBuilder builder, TopicDetails details) {
        return builder.names(details.names().isEmpty() ? Map.of() : new EnumMap<>(details.names()))
                .descriptions(details.descriptions())
                .description(details.descriptions().get(Language.FR))
                .category(details.category())
                .imageUrl(details.imageUrl())
                .bannerUrl(details.bannerUrl())
                .pictogramUrl(details.pictogramUrl())
                .titles(details.titles().isEmpty() ? null : details.titles())
                .official(details.official());
    }
}
