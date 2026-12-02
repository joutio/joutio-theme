package com.joutio.theme.domain.model;

/** Un sujet entre dans les sujets suivis d'un joueur, ou en sort. */
public sealed interface FollowedTopicsEventResponse {

    record Added(String topicId) implements FollowedTopicsEventResponse {
    }

    record Removed(String topicId) implements FollowedTopicsEventResponse {
    }
}
