package com.joutio.theme.domain.query;

import org.jmolecules.architecture.cqrs.QueryModel;

/** Utilisations d'une URL d'image : vignette, bannière, pictogramme de sujet, illustration de question. */
@QueryModel
public record ImageReferenceCount(String imageUrl, long count) {
}
