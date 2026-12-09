package com.joutio.theme.domain.model;

import com.joutio.theme.domain.identifier.QuestionIdentifier;
import org.jmolecules.ddd.types.ValueObject;

/**
 * Compteurs de réponses humaines d'une question, base du calcul de sa difficulté.
 *
 * @param answerCount  total des réponses enregistrées (réponses fausses et timeouts inclus)
 * @param correctCount réponses justes
 */
public record QuestionAnswerStats(QuestionIdentifier questionId, int answerCount, int correctCount)
        implements ValueObject {

    public static QuestionAnswerStats empty(QuestionIdentifier questionId) {
        return new QuestionAnswerStats(questionId, 0, 0);
    }

    public QuestionAnswerStats withAnswer(boolean correct) {
        int nextCorrect = correctCount;
        if (correct) {
            nextCorrect++;
        }
        return new QuestionAnswerStats(questionId, answerCount + 1, nextCorrect);
    }
}
