package com.joutio.theme.domain.model;

import java.util.List;

/**
 * Les sujets suivis par un joueur en ressource ({@link com.joutio.theme.domain.query.TopicQuery.GetFollowedTopicsQuery},
 * lue par lui seul) : leurs ids, les plus récemment suivis d'abord. Tenue à jour par les
 * {@link FollowedTopicsEventResponse}.
 *
 * @param version compteur de la liste
 */
public record FollowedTopicsResponse(String userId, List<String> topicIds, long version) {
}
