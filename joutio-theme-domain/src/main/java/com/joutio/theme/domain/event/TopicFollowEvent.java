package com.joutio.theme.domain.event;

import java.time.Instant;

/** Un joueur suit un sujet, ou ne le suit plus. */
public sealed interface TopicFollowEvent {

    String topicId();

    String userId();

    record TopicFollowedEvent(String topicId, String userId, Instant followedAt) implements TopicFollowEvent {
    }

    record TopicUnfollowedEvent(String topicId, String userId, Instant unfollowedAt) implements TopicFollowEvent {
    }
}
