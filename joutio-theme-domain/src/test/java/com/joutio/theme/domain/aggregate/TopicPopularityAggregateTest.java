package com.joutio.theme.domain.aggregate;

import com.joutio.theme.domain.command.TopicPopularityCommand.CountApprovedQuestionCommand;
import com.joutio.theme.domain.command.TopicPopularityCommand.CountTopicFollowerCommand;
import com.joutio.theme.domain.command.TopicPopularityCommand.CountTopicGameCommand;
import com.joutio.theme.domain.command.TopicPopularityCommand.MarkTopicPublishedCommand;
import com.joutio.theme.domain.event.TopicPopularityEvent.Source;
import com.joutio.theme.domain.event.TopicPopularityEvent.TopicPopularityChangedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

class TopicPopularityAggregateTest {

    private static final Instant AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant LATER = AT.plusSeconds(60);

    private AggregateTestFixture<TopicPopularityAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(TopicPopularityAggregate.class);
    }

    @Test
    void counts_a_follower_once() {
        fixture.givenNoPriorActivity()
                .when(CountTopicFollowerCommand.of("t1", "u1", true, AT))
                .expectEvents(new TopicPopularityChangedEvent("t1", Source.FOLLOWER, "u1", true, 1, 0, 0, null, AT));
        fixture.given(new TopicPopularityChangedEvent("t1", Source.FOLLOWER, "u1", true, 1, 0, 0, null, AT))
                .when(CountTopicFollowerCommand.of("t1", "u1", true, LATER))
                .expectNoEvents();
    }

    @Test
    void uncounts_a_follower_who_leaves() {
        fixture.given(new TopicPopularityChangedEvent("t1", Source.FOLLOWER, "u1", true, 1, 0, 0, null, AT))
                .when(CountTopicFollowerCommand.of("t1", "u1", false, LATER))
                .expectEvents(new TopicPopularityChangedEvent("t1", Source.FOLLOWER, "u1", false, 0, 0, 0, null,
                        LATER));
        fixture.givenNoPriorActivity()
                .when(CountTopicFollowerCommand.of("t1", "u1", false, AT))
                .expectNoEvents();
    }

    @Test
    void counts_a_game_once() {
        fixture.given(new TopicPopularityChangedEvent("t1", Source.GAME, "g1", true, 0, 1, 0, null, AT))
                .when(CountTopicGameCommand.of("t1", "g1", LATER))
                .expectNoEvents();
        fixture.given(new TopicPopularityChangedEvent("t1", Source.GAME, "g1", true, 0, 1, 0, null, AT))
                .when(CountTopicGameCommand.of("t1", "g2", LATER))
                .expectEvents(new TopicPopularityChangedEvent("t1", Source.GAME, "g2", true, 0, 2, 0, null, LATER));
    }

    @Test
    void an_approved_question_freshens_the_topic() {
        fixture.givenNoPriorActivity()
                .when(CountApprovedQuestionCommand.of("t1", "q1", true, AT))
                .expectEvents(new TopicPopularityChangedEvent("t1", Source.APPROVED_QUESTION, "q1", true, 0, 0, 1, AT,
                        AT));
    }

    @Test
    void a_publication_freshens_the_topic_but_never_back_in_time() {
        fixture.given(new TopicPopularityChangedEvent("t1", Source.APPROVED_QUESTION, "q1", true, 0, 0, 1, LATER,
                        LATER))
                .when(MarkTopicPublishedCommand.of("t1", AT))
                .expectNoEvents();
        fixture.givenNoPriorActivity()
                .when(MarkTopicPublishedCommand.of("t1", AT))
                .expectEvents(new TopicPopularityChangedEvent("t1", Source.PUBLICATION, "t1", true, 0, 0, 0, AT, AT));
    }
}
