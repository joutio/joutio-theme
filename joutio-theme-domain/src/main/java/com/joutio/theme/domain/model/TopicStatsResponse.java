package com.joutio.theme.domain.model;

/**
 * Les compteurs d'un sujet ({@link com.joutio.theme.domain.query.TopicQuery.GetTopicStatsQuery}) : abonnés, questions
 * jouables, parties. Valeur calculée depuis d'autres agrégats et contextes (abonnements, questions, parties), émise en
 * entier à chaque changement.
 *
 * @param questions questions approuvées
 * @param games     parties créées sur le sujet, bots compris
 * @param version   compteur des statistiques du sujet
 */
public record TopicStatsResponse(String topicId, int followers, int questions, int games, long version) {
}
