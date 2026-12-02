package com.joutio.theme.domain.model;

import java.util.List;

/**
 * Les sujets dont un joueur est membre ({@link com.joutio.theme.domain.query.TopicQuery.GetTopicsByMemberQuery}),
 * brouillons compris : ses sujets créés ({@code CREATOR}) et ceux auxquels il contribue. Tenue à jour par les
 * {@link TopicsByMemberEventResponse} ; chaque sujet suit ensuite sa propre ressource.
 *
 * @param version compteur de la liste du joueur
 */
public record TopicsByMemberResponse(String userId, List<TopicMembershipResponse> topics, long version) {
}
