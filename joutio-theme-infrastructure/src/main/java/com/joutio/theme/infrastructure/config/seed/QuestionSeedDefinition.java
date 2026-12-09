package com.joutio.theme.infrastructure.config.seed;

import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionDifficulty;
import org.jspecify.annotations.Nullable;

/**
 * Définition validée d'une question issue d'un fichier de seed YAML : un contenu par langue disponible (le français
 * toujours, l'anglais optionnel) et une difficulté initiale optionnelle, remplacée par le calcul sur les réponses
 * réelles dès que l'échantillon suffit.
 */
public record QuestionSeedDefinition(
        QuestionContents contents,
        QuestionChoice correctAnswer,
        @Nullable MediaUrl imageUrl,
        @Nullable QuestionDifficulty difficulty) {
}
