package com.joutio.theme.application.projection;

import com.joutio.game.domain.event.GameEvent;
import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.model.Topic;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDetails;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.TopicPlayedGameRefRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.TopicQuery;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TopicProjectionTest {

    private static final Instant AT = Instant.parse("2026-12-01T12:00:00Z");
    private static final TopicDetails DETAILS = new TopicDetails(Map.of(Language.FR, "Cinéma"),
            Map.of(Language.FR, "Tout le cinéma"), TopicCategory.MOVIES, null, null, null, Map.of(), false);

    private final TopicRepositoryPort topics = mock(TopicRepositoryPort.class);
    private final TopicPlayedGameRefRepositoryPort games = mock(TopicPlayedGameRefRepositoryPort.class);
    private final QueryUpdateEmitter emitter = mock(QueryUpdateEmitter.class);
    private final TopicProjection projection = new TopicProjection(topics, games, emitter);

    @Test
    void created_savesADraftWhoseCreatorIsTheOnlyMemberAndEmitsTheEvent() {
        TopicEvent.TopicCreatedEvent created = new TopicEvent.TopicCreatedEvent("t1", "creator", DETAILS, AT);

        projection.on(created, 0, AT);

        Topic saved = saved();
        assertThat(saved.status()).isEqualTo(TopicStatus.DRAFT);
        assertThat(saved.members()).containsExactly(Map.entry("creator", TopicTeamRole.CREATOR));
        assertThat(saved.version()).isZero();
        assertThat(emitted().payload()).isEqualTo(created);
    }

    @Test
    void memberSet_savesTheTeamAtTheEventSequenceAndEmitsTheEvent() {
        when(topics.findById("t1")).thenReturn(Optional.of(topic()));

        projection.on(new TopicEvent.TopicMemberSetEvent("t1", "w", TopicTeamRole.WRITER, "creator", AT), 6, AT);

        assertThat(saved().members()).containsEntry("w", TopicTeamRole.WRITER);
        assertThat(saved().version()).isEqualTo(6);
        assertThat(emitted().sequenceNumber()).isEqualTo(6);
    }

    @Test
    void deleted_removesTheTopicAndStillEmitsTheEvent() {
        projection.on(new TopicEvent.TopicDeletedEvent("t1", "creator", AT), 3, AT);

        verify(topics).deleteById("t1");
        verify(topics, never()).save(any());
        assertThat(emitted().payload()).isInstanceOf(TopicEvent.TopicDeletedEvent.class);
    }

    @Test
    void gameCreated_recordsTheGameForTheTrendingSort() {
        projection.on(new GameEvent.GameCreatedEvent("g1", "t1", "p1", "P1", null, null, null, null, null, null,
                null, AT));

        verify(games).record("g1", "t1", AT);
    }

    private static Topic topic() {
        return Topic.builder().topicId("t1").names(Map.of(Language.FR, "Cinéma")).category(TopicCategory.MOVIES)
                .status(TopicStatus.DRAFT).creatorId("creator").members(Map.of("creator", TopicTeamRole.CREATOR))
                .build();
    }

    private Topic saved() {
        ArgumentCaptor<Topic> captor = ArgumentCaptor.forClass(Topic.class);
        verify(topics, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        return captor.getValue();
    }

    @SuppressWarnings("unchecked")
    private EventEnvelope emitted() {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(emitter).emit(eq(TopicQuery.GetTopicQuery.class), any(Predicate.class), captor.capture());
        return (EventEnvelope) captor.getValue();
    }
}
