package com.joutio.theme.domain.model;

/**
 * Le plan d'un joueur, recopié côté commande des droits Premium d'identity, qui émet un fait à chaque octroi, retrait
 * ou échéance : le plan se lit tel quel, sans échéance à évaluer. Il porte les plafonds de création
 * (design/specs/screens/creation.md § 3 : sujets publiés par créateur, questions par sujet) et ouvre les droits Premium
 * de l'équipe d'un sujet ({@link TopicPermissions}, {@link TopicTeamRole#requiresPremium()}).
 */
public enum PlayerPlan {

    FREE(1, 30),
    PREMIUM(10, 150);

    private final int maxPublishedTopics;
    private final int maxQuestionsPerTopic;

    PlayerPlan(int maxPublishedTopics, int maxQuestionsPerTopic) {
        this.maxPublishedTopics = maxPublishedTopics;
        this.maxQuestionsPerTopic = maxQuestionsPerTopic;
    }

    public int maxPublishedTopics() {
        return maxPublishedTopics;
    }

    public int maxQuestionsPerTopic() {
        return maxQuestionsPerTopic;
    }

    public boolean premium() {
        return this == PREMIUM;
    }
}
