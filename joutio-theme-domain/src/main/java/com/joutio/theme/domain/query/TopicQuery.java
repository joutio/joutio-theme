package com.joutio.theme.domain.query;

import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicCategory;

import java.util.List;

/** Les lectures des sujets. */
public sealed interface TopicQuery {

    /** Le sujet ({@link Topic}), {@code null} s'il n'existe pas ; puis sa valeur à chaque changement. */
    record GetTopicQuery(TopicIdentifier topicId) implements TopicQuery {
    }

    /** La popularité du sujet ({@link TopicPopularity}), à zéro tant que rien n'est compté ; puis sa valeur à chaque changement. */
    record GetTopicPopularityQuery(TopicIdentifier topicId) implements TopicQuery {
    }

    /** Ce qui attend l'équipe du sujet ({@link TopicModeration}), à zéro tant que rien n'est compté. */
    record GetTopicModerationQuery(TopicIdentifier topicId) implements TopicQuery {
    }

    /** Les sujets dont le joueur est membre ({@code List<Topic>}), du plus récemment modifié, lus une fois. */
    record GetTopicsByMemberQuery(PlayerIdentifier playerId) implements TopicQuery {
    }

    /**
     * Les sujets, tous statuts ({@code SearchResponse<Topic>}). Filtres : {@code creatorId}, {@code status},
     * {@code category} ; tris : {@code updatedAt} (défaut, décroissant), {@code createdAt}.
     */
    record SearchTopicsQuery(SearchRequest request) implements TopicQuery {
    }

    /**
     * Le catalogue publié en cartes ({@code SearchResponse<TopicCard>}). Filtres : {@code name} (texte cherché dans
     * les noms, sans accents ni casse), {@code category}, {@code topicId} (les sujets suivis, préparés par l'appelant) ;
     * tris : {@code followers} (défaut), {@code games}, {@code freshAt}, {@code name}.
     */
    record SearchTopicCardsQuery(SearchRequest request) implements TopicQuery {
    }

    /** Sujets publiés par univers ({@code List<TopicFacetCount>}), avec les filtres du catalogue. */
    record GetTopicFacetsQuery(SearchRequest request) implements TopicQuery {
    }

    /**
     * Les sujets « En ce moment » ({@code List<TopicCard>}) : parties créées sur 24 h, puis toutes les parties, puis
     * le nom.
     */
    record GetTrendingTopicCardsQuery(int limit) implements TopicQuery {
    }

    /**
     * Sujets recommandés pour des centres d'intérêt ({@code List<TopicCard>}) : pour chaque univers, dans l'ordre
     * donné, ses {@code perCategory} sujets publiés les plus suivis hors {@code excludedTopicIds}.
     */
    record GetRecommendedTopicsQuery(List<TopicCategory> categories, List<TopicIdentifier> excludedTopicIds,
                                     int perCategory) implements TopicQuery {
    }

    /** Tous les sujets, triés par nom : options de la console ({@code List<StaffTopicOption>}). */
    record GetStaffTopicOptionsQuery() implements TopicQuery {
    }

    /** Utilisations de chaque URL d'image demandée ({@code List<ImageReferenceCount>}) : console des médias. */
    record CountImageReferencesQuery(List<String> imageUrls) implements TopicQuery {
    }
}
