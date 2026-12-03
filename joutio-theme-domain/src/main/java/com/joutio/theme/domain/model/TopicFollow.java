package com.joutio.theme.domain.model;

import com.joutio.theme.domain.command.TopicFollowCommand;
import com.joutio.theme.domain.event.TopicFollowEvent;

import java.time.Instant;

/**
 * Le suivi d'un sujet par un joueur ({@code TopicFollowAggregate}), clé {@code joueur:sujet}.
 *
 * @param followed  suivi en cours ; faux après « ne plus suivre »
 * @param changedAt date du dernier suivi ou du dernier abandon
 * @param version   séquence du dernier événement appliqué
 */
public record TopicFollow(String followId, String topicId, String userId, boolean followed, Instant changedAt,
                          long version) {

    /** Le suivi après {@code event}, de séquence {@code version}. */
    public static TopicFollow of(TopicFollowEvent event, long version) {
        String followId = TopicFollowCommand.followId(event.userId(), event.topicId());
        return switch (event) {
            case TopicFollowEvent.TopicFollowedEvent followed ->
                    new TopicFollow(followId, event.topicId(), event.userId(), true, followed.followedAt(), version);
            case TopicFollowEvent.TopicUnfollowedEvent unfollowed ->
                    new TopicFollow(followId, event.topicId(), event.userId(), false, unfollowed.unfollowedAt(),
                            version);
        };
    }
}
