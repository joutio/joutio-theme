package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;

import java.util.Set;

import org.jmolecules.architecture.cqrs.QueryModel;

/**
 * Couverture linguistique d'un sujet : questions approuvées présentes dans toutes les langues de {@code languages}.
 * Préparée à la création d'un ticket d'appariement, pour que la saga compare sans lecture.
 */
@QueryModel
public record QuestionLanguageCoverage(Set<Language> languages, int approvedCount) {
}
