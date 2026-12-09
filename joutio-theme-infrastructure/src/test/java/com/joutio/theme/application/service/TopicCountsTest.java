package com.joutio.theme.application.service;

import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.port.out.QuestionReportCountRepositoryPort;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.port.out.TopicFollowerRepositoryPort;
import com.joutio.theme.domain.port.out.TopicModerationRepositoryPort;
import com.joutio.theme.domain.port.out.TopicPlayedGameRepositoryPort;
import com.joutio.theme.domain.port.out.TopicPopularityRepositoryPort;
import com.joutio.theme.domain.query.TopicPopularity;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TopicCountsTest {

    private static final Instant BEFORE = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");

    private final TopicPopularityRepositoryPort popularities = mock(TopicPopularityRepositoryPort.class);
    private final TopicFollowerRepositoryPort followers = mock(TopicFollowerRepositoryPort.class);
    private final TopicPlayedGameRepositoryPort games = mock(TopicPlayedGameRepositoryPort.class);
    private final QuestionRepositoryPort questions = mock(QuestionRepositoryPort.class);
    private final TopicCounts counts = new TopicCounts(popularities, mock(TopicModerationRepositoryPort.class),
            followers, games, questions, mock(QuestionReportCountRepositoryPort.class),
            mock(QueryUpdateEmitter.class));

    @Test
    void newApprovedQuestion_freshensTheTopic() {
        current(new TopicPopularity(TOPIC, 2, 5, 7, BEFORE, 3));
        sources(2, 5, 8);

        counts.refreshPopularity(TOPIC, NOW, false);

        assertThat(saved()).isEqualTo(new TopicPopularity(TOPIC, 2, 5, 8, NOW, 3));
    }

    @Test
    void newGame_keepsTheFreshness() {
        current(new TopicPopularity(TOPIC, 2, 5, 7, BEFORE, 3));
        sources(2, 6, 7);

        counts.refreshPopularity(TOPIC, NOW, false);

        assertThat(saved()).isEqualTo(new TopicPopularity(TOPIC, 2, 6, 7, BEFORE, 3));
    }

    @Test
    void unchangedCounts_writeNothing() {
        current(new TopicPopularity(TOPIC, 2, 5, 7, BEFORE, 3));
        sources(2, 5, 7);

        counts.refreshPopularity(TOPIC, NOW, false);

        verify(popularities, never()).save(any());
    }

    private void current(TopicPopularity popularity) {
        when(popularities.find(TOPIC)).thenReturn(Optional.of(popularity));
        when(popularities.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void sources(int followerCount, int gameCount, int approvedCount) {
        when(followers.countByTopic(TOPIC)).thenReturn(followerCount);
        when(games.countByTopic(TOPIC)).thenReturn(gameCount);
        when(questions.countByTopicAndStatus(TOPIC, QuestionStatus.APPROVED)).thenReturn(approvedCount);
    }

    private TopicPopularity saved() {
        ArgumentCaptor<TopicPopularity> saved = ArgumentCaptor.forClass(TopicPopularity.class);
        verify(popularities).save(saved.capture());
        return saved.getValue();
    }
}
