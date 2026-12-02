package com.joutio.theme.domain.query;

import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicSort;

import java.util.List;

public interface TopicQuery {


    /**
     * Facettes du catalogue : compteurs par catégorie pour les filtres courants. {@code nameQuery} est le texte brut
     * (normalisé par le handler) ; {@code followedBy} restreint aux sujets suivis par ce joueur ({@code null} = tous).
     */
    record TopicFacetsQuery(String nameQuery, String followedBy) implements TopicQuery {}

    /**
     * Page du catalogue publié en cartes ({@link com.joutio.theme.domain.model.TopicCardsPage}). {@code nameQuery} est
     * le texte brut (normalisé par le handler) ; {@code category}, {@code followedBy} (sujets suivis par ce joueur) et
     * le tri sont optionnels ({@code null} = pas de filtre / tri par défaut).
     */
    record GetTopicCardsPageQuery(
            String nameQuery, TopicCategory category, String followedBy, TopicSort sort, int page, int size)
            implements TopicQuery {}

    /**
     * Les sujets suivis par le joueur ({@link com.joutio.theme.domain.model.FollowedTopicsResponse}), puis chaque
     * suivi ou abandon en {@code EventEnvelope<FollowedTopicsEventResponse>}.
     */
    record GetFollowedTopicsQuery(String userId) implements TopicQuery {}

    /**
     * Sujets recommandés pour des centres d'intérêt, en cartes : pour chaque univers, dans l'ordre donné, ses
     * {@code perCategory} sujets publiés les plus suivis hors {@code excludedTopicIds} (sujets suivis du joueur). Un
     * univers sans assez de sujets n'est pas complété par un autre.
     */
    record GetRecommendedTopicsQuery(List<TopicCategory> categories, List<String> excludedTopicIds, int perCategory)
            implements TopicQuery {}



    /**
     * Page des thèmes créés par un utilisateur (tous statuts), du plus récemment modifié au plus ancien : le décompte
     * des sujets publiés d'un créateur, pour ses limites.
     */
    record GetTopicsByCreatorQuery(String creatorId, int page, int size) implements TopicQuery {}

    /**
     * Tous les sujets (brouillons et archivés compris), triés par nom — options de la console :
     * {@code List<AdminTopicOptionResponse>}.
     */
    record GetAdminTopicOptionsQuery() implements TopicQuery {}

    /**
     * Comptage, pour chaque URL demandée, des références dans le read model theme : couverture et
     * bannière de sujet, illustration de question (tous statuts confondus). Réservée aux surfaces
     * d'administration (console média du BFF).
     */
    record CountImageReferencesQuery(List<String> imageUrls) implements TopicQuery {}


    /** Query pour récupérer un thème par son ID */
    record GetTopicByIdQuery(String topicId) {}

    /**
     * Le sujet en ressource ({@link com.joutio.theme.domain.model.TopicResponse}, {@code null} s'il n'existe pas), puis
     * chaque nouvelle valeur entière.
     */
    record GetTopicQuery(String topicId) implements TopicQuery {}

    /**
     * Les compteurs du sujet ({@link com.joutio.theme.domain.model.TopicStatsResponse}), puis chaque nouvelle valeur
     * entière.
     */
    record GetTopicStatsQuery(String topicId) implements TopicQuery {}

    /**
     * L'équipe du sujet en ressource ({@link com.joutio.theme.domain.model.TopicTeamResponse}, {@code null} si le sujet
     * n'existe pas), puis chaque nouvelle valeur entière.
     */
    record GetTopicTeamQuery(String topicId) implements TopicQuery {}

    /** Les membres du sujet et leur rôle ({@link com.joutio.theme.domain.model.TopicTeam}), pour vérifier une commande. */
    record GetTopicMembersQuery(String topicId) {}

    /**
     * Les sujets dont le joueur est membre ({@link com.joutio.theme.domain.model.TopicsByMemberResponse}), puis chaque
     * entrée ou sortie en {@code EventEnvelope<TopicsByMemberEventResponse>}.
     */
    record GetTopicsByMemberQuery(String userId) implements TopicQuery {}

    /**
     * La file du sujet ({@link com.joutio.theme.domain.model.TopicQueueResponse}), puis chaque nouvelle valeur
     * entière.
     */
    record GetTopicQueueQuery(String topicId) implements TopicQuery {}
}
