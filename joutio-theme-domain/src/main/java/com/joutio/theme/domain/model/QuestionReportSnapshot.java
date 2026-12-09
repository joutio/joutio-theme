package com.joutio.theme.domain.model;

import java.util.Map;

import org.jmolecules.ddd.types.ValueObject;

/**
 * Contenu de la question tel que le joueur l'a vu au moment du signalement.
 *
 * <p>Les réponses sont indexées par la lettre du choix ({@code A}–{@code D}) ; les traductions
 * reprennent les contenus localisés de la partie. {@code language} est la langue d'affichage du
 * signalant, utilisée pour le rendu par défaut côté modération.</p>
 */
public record QuestionReportSnapshot(
        String questionText,
        String imageUrl,
        Map<String, String> answers,
        Map<String, QuestionReportTranslation> translations,
        String correctAnswer,
        String language
) implements ValueObject {

    public QuestionReportSnapshot {
        answers = answers == null ? Map.of() : Map.copyOf(answers);
        translations = translations == null ? Map.of() : Map.copyOf(translations);
    }
}
