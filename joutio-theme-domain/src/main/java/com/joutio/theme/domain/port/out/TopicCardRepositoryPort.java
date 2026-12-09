package com.joutio.theme.domain.port.out;

import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.query.TopicCard;
import com.joutio.theme.domain.query.TopicFacetCount;

import java.util.Collection;
import java.util.List;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** Le catalogue publié : chaque sujet publié et sa popularité, en cartes ({@link TopicCard}). */
@SecondaryPort
public interface TopicCardRepositoryPort {

    /** Filtres {@code name}, {@code category}, {@code topicId} ; tri par défaut {@code followers} décroissant. */
    SearchResponse<TopicCard> search(SearchRequest request);

    /** Sujets publiés par univers, avec les filtres du catalogue. */
    List<TopicFacetCount> countByCategory(SearchRequest request);

    /** Les sujets publiés d'un univers, les plus suivis d'abord, hors {@code excludedTopicIds}. */
    List<TopicCard> findMostFollowed(TopicCategory category, Collection<TopicIdentifier> excludedTopicIds, int limit);

    /** Tous les sujets publiés. */
    List<TopicCard> findPublished();
}
