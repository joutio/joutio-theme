package com.joutio.theme.domain.query;

import com.joutio.theme.domain.model.TopicCategory;

import org.jmolecules.architecture.cqrs.QueryModel;

/** Sujets publiés d'un univers, pour les filtres du catalogue. */
@QueryModel
public record TopicFacetCount(TopicCategory category, long count) {
}
