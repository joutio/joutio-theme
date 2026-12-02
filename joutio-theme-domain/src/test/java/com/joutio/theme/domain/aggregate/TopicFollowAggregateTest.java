package com.joutio.theme.domain.aggregate;

import com.joutio.theme.domain.command.TopicFollowCommand.FollowTopicCommand;
import com.joutio.theme.domain.command.TopicFollowCommand.UnfollowTopicCommand;
import com.joutio.theme.domain.event.TopicFollowEvent.TopicFollowedEvent;
import com.joutio.theme.domain.event.TopicFollowEvent.TopicUnfollowedEvent;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.matchers.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.axonframework.test.matchers.Matchers.exactSequenceOf;
import static org.axonframework.test.matchers.Matchers.messageWithPayload;

class TopicFollowAggregateTest {

    private static final Instant AT = Instant.parse("2026-12-01T10:00:00Z");

    private AggregateTestFixture<TopicFollowAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(TopicFollowAggregate.class);
    }

    @Test
    void follows_once() {
        fixture.givenNoPriorActivity()
                .when(FollowTopicCommand.of("t1", "u1"))
                .expectEventsMatching(exactSequenceOf(messageWithPayload(Matchers.matches(event ->
                        event instanceof TopicFollowedEvent followed
                                && followed.topicId().equals("t1") && followed.userId().equals("u1"))),
                        Matchers.andNoMore()));
        fixture.given(new TopicFollowedEvent("t1", "u1", AT))
                .when(FollowTopicCommand.of("t1", "u1"))
                .expectNoEvents();
    }

    @Test
    void unfollows_once_and_follows_again() {
        fixture.given(new TopicFollowedEvent("t1", "u1", AT))
                .when(UnfollowTopicCommand.of("t1", "u1"))
                .expectEventsMatching(exactSequenceOf(messageWithPayload(Matchers.matches(event ->
                        event instanceof TopicUnfollowedEvent)), Matchers.andNoMore()));
        fixture.given(new TopicFollowedEvent("t1", "u1", AT), new TopicUnfollowedEvent("t1", "u1", AT))
                .when(UnfollowTopicCommand.of("t1", "u1"))
                .expectNoEvents();
        fixture.given(new TopicFollowedEvent("t1", "u1", AT), new TopicUnfollowedEvent("t1", "u1", AT))
                .when(FollowTopicCommand.of("t1", "u1"))
                .expectEventsMatching(exactSequenceOf(messageWithPayload(Matchers.matches(event ->
                        event instanceof TopicFollowedEvent)), Matchers.andNoMore()));
    }

    @Test
    void unfollowing_a_topic_never_followed_does_nothing() {
        fixture.givenNoPriorActivity()
                .when(UnfollowTopicCommand.of("t1", "u1"))
                .expectNoEvents();
    }
}
