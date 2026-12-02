package com.joutio.theme.domain.aggregate;

import static com.joutio.theme.domain.model.TopicRules.MAX_BANNER_URL_LENGTH;
import static com.joutio.theme.domain.model.TopicRules.MAX_DESCRIPTION_LENGTH;
import static com.joutio.theme.domain.model.TopicRules.MAX_IMAGE_URL_LENGTH;
import static com.joutio.theme.domain.model.TopicRules.MAX_NAME_LENGTH;
import static com.joutio.theme.domain.model.TopicRules.MAX_PICTOGRAM_URL_LENGTH;
import static com.joutio.theme.domain.model.TopicRules.MIN_QUESTIONS_TO_PUBLISH;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.command.TopicCommand;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicDetails;
import com.joutio.theme.domain.model.TopicPermissions;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicTitles;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Cycle de vie d'un sujet : détails éditables, état (brouillon, publié, fermé), équipe. Les droits viennent du
 * {@link Requester} de chaque commande et du rôle qu'il tient dans l'équipe ({@link TopicPermissions}).
 */
@Aggregate
public class TopicAggregate {

    public static final String AUTHOR_REQUEST = "AUTHOR_REQUEST";

    @AggregateIdentifier private String topicId;
    private String creatorId;
    private TopicDetails details;
    private TopicStatus status;
    private boolean closed;
    private final Map<String, TopicTeamRole> team = new HashMap<>();

    protected TopicAggregate() {}

    @CommandHandler
    public TopicAggregate(TopicCommand.CreateTopicCommand command) {
        Requester requester = command.requester();
        if (requester == null || requester.userId() == null || requester.userId().isBlank()) {
            throw new TopicProblems.CreatorIdEmptyProblem(command.topicId());
        }
        if (command.official() && !requester.staff()) {
            throw new TopicProblems.TopicNotOwnerProblem(command.topicId(), requester.userId());
        }
        TopicDetails details = new TopicDetails(command.names(), command.descriptions(), command.category(),
                command.imageUrl(), null, command.pictogramUrl(),
                TopicTitles.normalize(command.topicId(), command.titles()), command.official());
        validate(command.topicId(), details);
        AggregateLifecycle.apply(new TopicEvent.TopicCreatedEvent(command.topicId(), requester.userId(), details,
                Instant.now()));
    }

    @CommandHandler
    public void handle(TopicCommand.EditTopicCommand command) {
        requireManager(command.requester());
        TopicDetails next = command.patch().applyTo(details);
        next = new TopicDetails(next.names(), next.descriptions(), next.category(), next.imageUrl(), next.bannerUrl(),
                next.pictogramUrl(), TopicTitles.normalize(topicId, next.titles()), next.official());
        validate(topicId, next);
        edit(next, command.requester());
    }

    @CommandHandler
    public void handle(TopicCommand.SetTopicOfficialCommand command) {
        requireStaff(command.requester());
        edit(details.withOfficial(command.official()), command.requester());
    }

    @CommandHandler
    public void handle(TopicCommand.PublishTopicCommand command, QuestionRepositoryPort questions) {
        requireManager(command.requester());
        if (status != TopicStatus.DRAFT) {
            throw new TopicProblems.TopicNotInDraftProblem(topicId);
        }
        if (closed) {
            throw new TopicProblems.TopicClosedProblem(topicId);
        }
        // Jouable = 7 questions approuvées dans une même langue : le tirage exige la langue des joueurs.
        int playable = questions.countPlayableByTopicId(topicId);
        if (playable < MIN_QUESTIONS_TO_PUBLISH) {
            throw new QuestionProblems.NotEnoughApprovedQuestionsProblem(topicId, playable, MIN_QUESTIONS_TO_PUBLISH);
        }
        changeStatus(TopicStatus.PUBLISHED, false, null, command.requester());
    }

    @CommandHandler
    public void handle(TopicCommand.DraftTopicCommand command) {
        requireManager(command.requester());
        if (status == TopicStatus.PUBLISHED) {
            changeStatus(TopicStatus.DRAFT, closed, command.reason(), command.requester());
        }
    }

    @CommandHandler
    public void handle(TopicCommand.CloseTopicCommand command) {
        requireStaff(command.requester());
        if (!closed) {
            changeStatus(TopicStatus.DRAFT, true, command.reason(), command.requester());
        }
    }

    @CommandHandler
    public void handle(TopicCommand.ReopenTopicCommand command) {
        requireStaff(command.requester());
        if (closed) {
            changeStatus(status, false, null, command.requester());
        }
    }

    @CommandHandler
    public void handle(TopicCommand.DeleteTopicCommand command) {
        Requester requester = command.requester();
        if (!requester.staff() && !Objects.equals(creatorId, requester.userId())) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId, requester.userId());
        }
        if (status != TopicStatus.DRAFT) {
            throw new TopicProblems.TopicNotInDraftProblem(topicId);
        }
        AggregateLifecycle.apply(new TopicEvent.TopicDeletedEvent(topicId, requester.userId(), Instant.now()));
    }

    @CommandHandler
    public void handle(TopicCommand.SetTopicMemberCommand command) {
        TopicPermissions permissions = requireManager(command.requester());
        if (!permissions.canAddMembers()) {
            throw new TopicProblems.TopicPremiumRequiredProblem(topicId);
        }
        if (command.userId() == null || command.userId().isBlank() || command.role() == null
                || command.role() == TopicTeamRole.CREATOR || command.userId().equals(creatorId)) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId, command.requester().userId());
        }
        if (command.role() == TopicTeamRole.ADMIN && !command.memberPremium()) {
            throw new TopicProblems.TopicPremiumRequiredProblem(topicId);
        }
        if (team.get(command.userId()) != command.role()) {
            AggregateLifecycle.apply(new TopicEvent.TopicMemberSetEvent(topicId, command.userId(), command.role(),
                    command.requester().userId(), Instant.now()));
        }
    }

    @CommandHandler
    public void handle(TopicCommand.RemoveTopicMemberCommand command) {
        requireManager(command.requester());
        if (Objects.equals(creatorId, command.userId())) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId, command.requester().userId());
        }
        if (team.containsKey(command.userId())) {
            AggregateLifecycle.apply(new TopicEvent.TopicMemberRemovedEvent(topicId, command.userId(),
                    command.requester().userId(), Instant.now()));
        }
    }

    @EventSourcingHandler
    public void on(TopicEvent.TopicCreatedEvent event) {
        topicId = event.topicId();
        creatorId = event.creatorId();
        details = event.details();
        status = TopicStatus.DRAFT;
    }

    @EventSourcingHandler
    public void on(TopicEvent.TopicEditedEvent event) {
        details = event.details();
    }

    @EventSourcingHandler
    public void on(TopicEvent.TopicStatusChangedEvent event) {
        status = event.status();
        closed = event.closed();
    }

    @EventSourcingHandler
    public void on(TopicEvent.TopicMemberSetEvent event) {
        team.put(event.userId(), event.role());
    }

    @EventSourcingHandler
    public void on(TopicEvent.TopicMemberRemovedEvent event) {
        team.remove(event.userId());
    }

    @EventSourcingHandler
    public void on(TopicEvent.TopicDeletedEvent event) {
        AggregateLifecycle.markDeleted();
    }

    private void edit(TopicDetails next, Requester requester) {
        if (!next.equals(details)) {
            AggregateLifecycle.apply(new TopicEvent.TopicEditedEvent(topicId, next, requester.userId(), Instant.now()));
        }
    }

    private void changeStatus(TopicStatus next, boolean nextClosed, String reason, Requester requester) {
        AggregateLifecycle.apply(new TopicEvent.TopicStatusChangedEvent(topicId, next, nextClosed, reason,
                requester.userId(), Instant.now()));
    }

    private TopicPermissions requireManager(Requester requester) {
        TopicPermissions permissions = requester.permissions(role(requester.userId()));
        if (!permissions.canManage()) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId, requester.userId());
        }
        return permissions;
    }

    private void requireStaff(Requester requester) {
        if (!requester.staff()) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId, requester.userId());
        }
    }

    private TopicTeamRole role(String userId) {
        return Objects.equals(creatorId, userId) ? TopicTeamRole.CREATOR : team.get(userId);
    }

    private static void validate(String topicId, TopicDetails details) {
        Map<Language, String> names = details.names();
        if (names.get(Language.FR) == null || names.get(Language.FR).isBlank()) {
            throw new TopicProblems.TopicNameEmptyProblem(topicId);
        }
        names.values().forEach(name -> {
            if (name == null || name.isBlank()) {
                throw new TopicProblems.TopicNameEmptyProblem(topicId);
            }
            if (name.length() > MAX_NAME_LENGTH) {
                throw new TopicProblems.TopicNameTooLongProblem(topicId, MAX_NAME_LENGTH);
            }
        });
        details.descriptions().values().forEach(description -> {
            if (description.length() > MAX_DESCRIPTION_LENGTH) {
                throw new TopicProblems.TopicDescriptionTooLongProblem(topicId, MAX_DESCRIPTION_LENGTH);
            }
        });
        if (details.category() == null) {
            throw new TopicProblems.TopicCategoryEmptyProblem(topicId);
        }
        if (tooLong(details.imageUrl(), MAX_IMAGE_URL_LENGTH)) {
            throw new TopicProblems.TopicImageUrlTooLongProblem(topicId, MAX_IMAGE_URL_LENGTH);
        }
        if (tooLong(details.bannerUrl(), MAX_BANNER_URL_LENGTH)) {
            throw new TopicProblems.TopicBannerUrlTooLongProblem(topicId, MAX_BANNER_URL_LENGTH);
        }
        if (tooLong(details.pictogramUrl(), MAX_PICTOGRAM_URL_LENGTH)) {
            throw new TopicProblems.TopicPictogramUrlTooLongProblem(topicId, MAX_PICTOGRAM_URL_LENGTH);
        }
    }

    private static boolean tooLong(String value, int max) {
        return value != null && value.length() > max;
    }
}
