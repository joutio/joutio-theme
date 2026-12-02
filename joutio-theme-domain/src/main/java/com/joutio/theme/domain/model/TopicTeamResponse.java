package com.joutio.theme.domain.model;

import java.util.List;

/**
 * L'équipe d'un sujet en ressource ({@link com.joutio.theme.domain.query.TopicQuery.GetTopicTeamQuery}) : créateur,
 * administrateurs et rédacteurs, en ids, émise en entier à chaque changement.
 *
 * @param version séquence du dernier événement de {@code TopicAggregate} appliqué
 */
public record TopicTeamResponse(String topicId, List<TopicMemberResponse> members, long version) {
}
