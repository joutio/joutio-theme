package com.joutio.theme.domain.model;

import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

/**
 * La question telle que le joueur l'a jouée au moment du signalement, préparée par le BFF depuis la partie : ses
 * contenus localisés, sa bonne réponse et son image.
 */
public record QuestionReportSnapshot(
        QuestionContents contents,
        QuestionChoice correctAnswer,
        @Nullable MediaUrl imageUrl) implements ValueObject {
}
