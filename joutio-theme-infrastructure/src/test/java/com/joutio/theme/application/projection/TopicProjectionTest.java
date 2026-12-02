package com.joutio.theme.application.projection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.joutio.game.domain.event.GameEvent;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.application.service.TopicCountersService;
import com.joutio.theme.application.service.TopicTeamService;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.Topic;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDetails;
import com.joutio.theme.domain.model.TopicResponse;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.event.TopicFollowEvent;
import com.joutio.theme.application.service.FollowedTopicsService;
import com.joutio.theme.domain.port.out.TopicFollowerRefRepositoryPort;
import com.joutio.theme.domain.port.out.TopicPlayedGameRefRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import com.joutio.theme.domain.query.TopicQuery;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

class TopicProjectionTest {

    private static final Instant AT = Instant.parse("2026-12-01T12:00:00Z");
    private static final TopicDetails DETAILS = new TopicDetails(Map.of(Language.FR, "Cinéma"),
            Map.of(Language.FR, "Tout le cinéma"), TopicCategory.MOVIES, null, null, null, Map.of(), false);

    private final TopicRepositoryPort topics = mock(TopicRepositoryPort.class);
    private final TopicTeamRepositoryPort teams = mock(TopicTeamRepositoryPort.class);
    private final TopicFollowerRefRepositoryPort followers = mock(TopicFollowerRefRepositoryPort.class);
    private final TopicPlayedGameRefRepositoryPort games = mock(TopicPlayedGameRefRepositoryPort.class);
    private final QuestionRepositoryPort questions = mock(QuestionRepositoryPort.class);
    private final TopicTeamService teamResources = mock(TopicTeamService.class);
    private final TopicCountersService counters = mock(TopicCountersService.class);
    private final QueryUpdateEmitter emitter = mock(QueryUpdateEmitter.class);
    private final FollowedTopicsService followedTopics = mock(FollowedTopicsService.class);
    private final TopicProjection projection = new TopicProjection(topics, teams, followers, games, questions,
            teamResources, counters, followedTopics, emitter);

    @Test
    void created_savesTheTopicEmitsItAndEntersTheCreatorInTheTeam() {
        when(games.countByTopicId("t1")).thenReturn(3);

        projection.on(new TopicEvent.TopicCreatedEvent("t1", "creator", DETAILS, AT), 0);

        Topic saved = saved();
        assertThat(saved.status()).isEqualTo(TopicStatus.DRAFT);
        assertThat(saved.description()).isEqualTo("Tout le cinéma");
        assertThat(saved.gamesCounter()).isEqualTo(3);
        assertThat(emitted().names()).containsEntry(Language.FR, "Cinéma");
        verify(teamResources).memberSet("t1", "creator", TopicTeamRole.CREATOR, 0, AT);
        verify(counters).statsChanged("t1", AT);
    }

    @Test
    void edited_savesAtTheEventSequenceAndEmitsTheWholeTopic() {
        when(topics.findById("t1")).thenReturn(Optional.of(topic(Map.of(QuestionStatus.APPROVED, 0))));
        TopicDetails renamed = new TopicDetails(Map.of(Language.FR, "Films", Language.EN, "Movies"),
                DETAILS.descriptions(), DETAILS.category(), null, "https://b/1.webp", null, Map.of(), false);

        projection.on(new TopicEvent.TopicEditedEvent("t1", renamed, "creator", AT), 7);

        assertThat(saved().version()).isEqualTo(7);
        TopicResponse response = emitted();
        assertThat(response.names()).containsEntry(Language.EN, "Movies");
        assertThat(response.bannerUrl()).isEqualTo("https://b/1.webp");
        assertThat(response.version()).isEqualTo(7);
    }

    @Test
    void published_bumpsQuestionsChangedAt() {
        when(topics.findById("t1")).thenReturn(Optional.of(topic(Map.of(QuestionStatus.APPROVED, 7))));

        projection.on(new TopicEvent.TopicStatusChangedEvent("t1", TopicStatus.PUBLISHED, false, null, "creator",
                AT), 4);

        assertThat(saved().questionsChangedAt()).isEqualTo(AT);
        assertThat(emitted().status()).isEqualTo(TopicStatus.PUBLISHED);
    }

    @Test
    void closed_keepsItsReasonForTheTeam() {
        when(topics.findById("t1")).thenReturn(Optional.of(topic(Map.of())));

        projection.on(new TopicEvent.TopicStatusChangedEvent("t1", TopicStatus.DRAFT, true, "Copie", "admin", AT),
                5);

        assertThat(emitted().closedReason()).isEqualTo("Copie");
    }

    @Test
    void memberSet_writesTheTeamAndOnlyMovesTheTopicVersion() {
        when(topics.findById("t1")).thenReturn(Optional.of(topic(Map.of())));

        projection.on(new TopicEvent.TopicMemberSetEvent("t1", "w", TopicTeamRole.WRITER, "creator", AT), 6);

        verify(teams).setMember("t1", "w", TopicTeamRole.WRITER);
        assertThat(saved().version()).isEqualTo(6);
        verify(emitter, never()).emit(eq(TopicQuery.GetTopicQuery.class), any(Predicate.class), any(Object.class));
        verify(teamResources).memberSet("t1", "w", TopicTeamRole.WRITER, 6, AT);
    }

    @Test
    void approvedQuestion_bumpsQuestionsChangedAtWhenTheApprovedCountGrows() {
        when(topics.findById("t1")).thenReturn(Optional.of(topic(Map.of(QuestionStatus.APPROVED, 3))));
        when(questions.countByTopicIdAndStatus("t1", QuestionStatus.APPROVED)).thenReturn(4);

        projection.on(new QuestionEvent.QuestionStatusChangedEvent("q1", "t1", QuestionStatus.APPROVED,
                QuestionStatus.PENDING, null, null, null, "creator", AT));

        assertThat(saved().questionsChangedAt()).isEqualTo(AT);
        verify(counters).statsChanged("t1", AT);
    }

    @Test
    void rejectedQuestion_keepsQuestionsChangedAtWhenTheApprovedCountIsUnchanged() {
        Instant before = Instant.parse("2026-11-01T00:00:00Z");
        when(topics.findById("t1")).thenReturn(Optional.of(topic(Map.of(QuestionStatus.APPROVED, 3)).toBuilder()
                .questionsChangedAt(before).build()));
        when(questions.countByTopicIdAndStatus("t1", QuestionStatus.APPROVED)).thenReturn(3);

        projection.on(new QuestionEvent.QuestionStatusChangedEvent("q1", "t1", QuestionStatus.REJECTED,
                QuestionStatus.PENDING, "Faux", null, null, "creator", AT));

        assertThat(saved().questionsChangedAt()).isEqualTo(before);
    }

    @Test
    void editedQuestion_onlyBumpsUpdatedAt() {
        when(topics.findById("t1")).thenReturn(Optional.of(topic(Map.of())));

        projection.on(new QuestionEvent.QuestionEditedEvent("q1", "t1", Map.of(), null, null, "author", AT));

        assertThat(saved().updatedAt()).isEqualTo(AT);
        assertThat(saved().questionsChangedAt()).isNull();
    }

    @Test
    void followed_recountsFollowersAndSignalsTheStats() {
        when(topics.findById("t1")).thenReturn(Optional.of(topic(Map.of())));
        when(followers.countByTopicId("t1")).thenReturn(5);

        projection.on(new TopicFollowEvent.TopicFollowedEvent("t1", "u1", AT));

        verify(followers).add("t1", "u1", AT);
        verify(followedTopics).added("u1", "t1", AT);
        assertThat(saved().followersCounter()).isEqualTo(5);
        verify(counters).statsChanged("t1", AT);
    }

    @Test
    void gameCreated_recountsGames() {
        when(topics.findById("t1")).thenReturn(Optional.of(topic(Map.of())));
        when(games.countByTopicId("t1")).thenReturn(9);

        projection.on(new GameEvent.GameCreatedEvent("g1", "t1", "p1", "P1", null, null, null, null, null, null,
                null, AT));

        verify(games).record("g1", "t1", AT);
        assertThat(saved().gamesCounter()).isEqualTo(9);
    }

    private static Topic topic(Map<QuestionStatus, Integer> counters) {
        return Topic.builder().topicId("t1").names(Map.of(Language.FR, "Cinéma")).category(TopicCategory.MOVIES)
                .status(TopicStatus.DRAFT).creatorId("creator").questionsCounter(counters).build();
    }

    private Topic saved() {
        ArgumentCaptor<Topic> captor = ArgumentCaptor.forClass(Topic.class);
        verify(topics, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        return captor.getValue();
    }

    @SuppressWarnings("unchecked")
    private TopicResponse emitted() {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(emitter).emit(eq(TopicQuery.GetTopicQuery.class), any(Predicate.class), captor.capture());
        return (TopicResponse) captor.getValue();
    }
}
