package com.joutio.theme.application.port.out;

import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.domain.query.TopicCard;
import com.joutio.theme.domain.query.TopicFacetCount;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.List;

/** Le catalogue publié : chaque sujet publié et sa popularité, en cartes ({@link TopicCard}). */
@SecondaryPort
public interface TopicCardRepositoryPort {

    /** Filtres {@code name}, {@code category}, {@code topicId} ; tri par défaut {@code followers} décroissant. */
    SearchResponse<TopicCard> search(SearchRequest request);

    /** Sujets publiés par univers, avec les filtres du catalogue. */
    List<TopicFacetCount> countByCategory(SearchRequest request);

    /** Tous les sujets publiés. */
    List<TopicCard> findPublished();
}
