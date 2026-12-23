package com.joutio.theme.domain.query;

import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;

import java.util.List;

/** Les lectures des sujets. */
public sealed interface TopicQuery {

    /** Le sujet ({@link Topic}), {@code null} s'il n'existe pas ; puis sa valeur à chaque changement. */
    record GetTopicQuery(TopicIdentifier topicId) implements TopicQuery {
    }

    /** La popularité du sujet ({@link TopicPopularity}), à zéro tant que rien n'est compté ; puis sa valeur à chaque changement. */
    record GetTopicPopularityQuery(TopicIdentifier topicId) implements TopicQuery {
    }

    /**
     * « Mes sujets » : les sujets dont le lecteur est membre, brouillons compris, vus par lui
     * ({@code SearchResponse<WorkshopTopic>}), du plus récemment modifié. Tri : {@code updatedAt} (défaut,
     * décroissant), {@code nameFr}. En abonnement, chaque changement d'un de ses sujets (le sujet, son équipe, ses
     * questions, ses signalements) pousse l'identifiant du sujet ({@link TopicIdentifier}), y compris au membre qui
     * vient d'en sortir.
     */
    record SearchWorkshopTopicsQuery(PlayerIdentifier viewerId, SearchRequest request) implements TopicQuery {
    }

    /**
     * « À traiter » : les sujets que le lecteur modère avec des questions à valider ou des signalements ouverts
     * ({@code List<WorkshopTopic>}), du plus récemment modifié.
     */
    record GetWorkshopTodoQuery(PlayerIdentifier viewerId) implements TopicQuery {
    }

    /** Un sujet de l'atelier vu par le lecteur ({@link WorkshopTopic}) ; refusé hors de l'équipe (staff excepté). */
    record GetTopicWorkshopQuery(TopicIdentifier topicId, PlayerIdentifier viewerId) implements TopicQuery {
    }

    /** Les plafonds de création du joueur et où il en est ({@link CreationQuota}). */
    record GetCreationQuotaQuery(PlayerIdentifier playerId) implements TopicQuery {
    }

    /**
     * Le sujet publié qui porte ce nom dans une langue, sans tenir compte des accents ni de la casse
     * ({@link TopicCard}), {@code null} s'il n'y en a pas : avertissement de « Nouveau sujet ».
     */
    record FindPublishedTopicByNameQuery(String name) implements TopicQuery {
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

    /** Tous les sujets, triés par nom : options de la console ({@code List<StaffTopicOption>}). */
    record GetStaffTopicOptionsQuery() implements TopicQuery {
    }

    /** Utilisations de chaque URL d'image demandée ({@code List<ImageReferenceCount>}) : console des médias. */
    record CountImageReferencesQuery(List<String> imageUrls) implements TopicQuery {
    }
}
