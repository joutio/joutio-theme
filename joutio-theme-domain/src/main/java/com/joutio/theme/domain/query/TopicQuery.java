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

    /** Les suivis en cours du joueur ({@code List<TopicFollow>}), les plus récents d'abord, lus une fois. */
    record GetFollowedTopicsQuery(String userId) implements TopicQuery {}

    /**
     * Le suivi d'un sujet par un joueur ({@link com.joutio.theme.domain.model.TopicFollow}), clé {@code joueur:sujet},
     * {@code null} s'il ne l'a jamais suivi ; puis ses événements.
     */
    record GetTopicFollowQuery(String followId) implements TopicQuery {}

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

    /** Le sujet ({@link com.joutio.theme.domain.model.Topic}), {@code null} s'il n'existe pas ; puis ses événements. */
    record GetTopicQuery(String topicId) implements TopicQuery {}

    /**
     * La popularité du sujet ({@link com.joutio.theme.domain.model.TopicPopularity}), {@code null} tant que rien n'est
     * compté ; puis ses événements.
     */
    record GetTopicPopularityQuery(String topicId) implements TopicQuery {}

    /**
     * Ce qui attend l'équipe du sujet ({@link com.joutio.theme.domain.model.TopicModeration}), {@code null} tant que
     * rien n'est compté ; puis ses événements.
     */
    record GetTopicModerationQuery(String topicId) implements TopicQuery {}

    /** Les membres du sujet et leur rôle ({@link com.joutio.theme.domain.model.TopicTeam}), pour vérifier une commande. */
    record GetTopicMembersQuery(String topicId) {}

    /** Les sujets dont le joueur est membre ({@code List<Topic>}), lus une fois. */
    record GetTopicsByMemberQuery(String userId) implements TopicQuery {}
}
