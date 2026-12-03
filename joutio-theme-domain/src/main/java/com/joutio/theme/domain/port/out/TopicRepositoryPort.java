package com.joutio.theme.domain.port.out;

import com.joutio.theme.domain.model.Topic;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicFacetCount;
import com.joutio.theme.domain.model.TopicPage;
import com.joutio.theme.domain.model.TopicSort;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TopicRepositoryPort {
    void save(Topic topic);
    Optional<Topic> findById(String topicId);
    boolean existsById(String topicId);
    void deleteById(String topicId);

    /**
     * Compteurs de sujets publiés par catégorie.
     *
     * @param normalizedName filtre texte normalisé ({@code null} = pas de filtre)
     * @param followedBy     sujets suivis par ce joueur seulement ({@code null} = tous)
     */
    List<TopicFacetCount> countByCategory(String normalizedName, String followedBy);

    /**
     * Page du catalogue publié, filtrée par texte et catégorie.
     *
     * @param normalizedName filtre texte normalisé ({@code null} = pas de filtre)
     * @param category       catégorie ({@code null} = toutes)
     * @param followedBy     sujets suivis par ce joueur seulement ({@code null} = tous)
     * @param sort           tri demandé ({@code null} = {@link TopicSort#POPULAR})
     * @param now            instant de référence de la fenêtre du tri {@link TopicSort#TRENDING}
     */
    TopicPage findPage(String normalizedName, TopicCategory category, String followedBy, TopicSort sort, Instant now,
                       int page, int size);

    /**
     * Les sujets publiés d'un univers, les plus suivis d'abord, hors {@code excludedTopicIds}.
     */
    List<Topic> findMostFollowed(TopicCategory category, Collection<String> excludedTopicIds, int limit);

    /**
     * Page des thèmes créés par un utilisateur (tous statuts), triés par dernière
     * modification décroissante.
     */
    TopicPage findByCreatorId(String creatorId, int page, int size);

    /** Les sujets dont le joueur est membre, créateur compris, du plus récemment modifié au plus ancien. */
    List<Topic> findByMember(String userId);

    /** Tous les thèmes, triés par nom FR — options de la console d'administration. */
    List<Topic> findAllForAdmin();
}
