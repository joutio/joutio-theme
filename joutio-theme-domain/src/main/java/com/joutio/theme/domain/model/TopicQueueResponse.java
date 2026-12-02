package com.joutio.theme.domain.model;

/**
 * Ce qui attend l'équipe d'un sujet ({@link com.joutio.theme.domain.query.TopicQuery.GetTopicQueueQuery}) : questions
 * à valider, questions avec des signalements ouverts, questions suspendues. Valeur calculée, émise en entière à chaque
 * changement.
 *
 * @param version compteur de la file du sujet
 */
public record TopicQueueResponse(String topicId, int pending, int reportedQuestions, int suspended, long version) {

    public static TopicQueueResponse empty(String topicId) {
        return new TopicQueueResponse(topicId, 0, 0, 0, 0);
    }
}
