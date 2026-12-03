package com.joutio.theme.domain.aggregate;

import com.joutio.theme.domain.command.TopicModerationCommand.RecordQuestionReportsCommand;
import com.joutio.theme.domain.command.TopicModerationCommand.RecordQuestionStatusCommand;
import com.joutio.theme.domain.event.TopicModerationEvent.TopicModerationChangedEvent;
import com.joutio.theme.domain.model.QuestionStatus;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

class TopicModerationAggregateTest {

    private static final Instant AT = Instant.parse("2026-12-01T10:00:00Z");

    private AggregateTestFixture<TopicModerationAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(TopicModerationAggregate.class);
    }

    @Test
    void a_new_question_waits_for_validation() {
        fixture.givenNoPriorActivity()
                .when(RecordQuestionStatusCommand.of("t1", "q1", QuestionStatus.PENDING, AT))
                .expectEvents(new TopicModerationChangedEvent("t1", "q1", true, false, false, 1, 0, 0, AT));
    }

    @Test
    void the_same_state_changes_nothing() {
        fixture.given(new TopicModerationChangedEvent("t1", "q1", true, false, false, 1, 0, 0, AT))
                .when(RecordQuestionStatusCommand.of("t1", "q1", QuestionStatus.PENDING, AT))
                .expectNoEvents();
    }

    @Test
    void a_suspension_keeps_the_open_reports() {
        fixture.given(new TopicModerationChangedEvent("t1", "q1", false, true, false, 0, 1, 0, AT))
                .when(RecordQuestionStatusCommand.of("t1", "q1", QuestionStatus.SUSPENDED, AT))
                .expectEvents(new TopicModerationChangedEvent("t1", "q1", false, true, true, 0, 1, 1, AT));
    }

    @Test
    void counts_every_question() {
        fixture.given(new TopicModerationChangedEvent("t1", "q1", true, false, false, 1, 0, 0, AT))
                .when(RecordQuestionReportsCommand.of("t1", "q2", true, AT))
                .expectEvents(new TopicModerationChangedEvent("t1", "q2", false, true, false, 1, 1, 0, AT));
    }

    @Test
    void a_deleted_question_leaves_the_counts() {
        fixture.given(new TopicModerationChangedEvent("t1", "q1", true, false, false, 1, 0, 0, AT))
                .when(RecordQuestionStatusCommand.of("t1", "q1", null, AT))
                .expectEvents(new TopicModerationChangedEvent("t1", "q1", false, false, false, 0, 0, 0, AT));
    }
}
