package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.QuestionProblems;
import org.jmolecules.ddd.types.ValueObject;

import java.util.EnumMap;
import java.util.Map;

/** Les quatre réponses d'une question dans une langue, une par choix A à D, aucune vide. */
public record QuestionAnswers(Map<QuestionChoice, String> values) implements ValueObject {

    public QuestionAnswers {
        if (values == null || values.size() != QuestionChoice.values().length) {
            throw new QuestionProblems.QuestionAnswersInvalidProblem();
        }
        Map<QuestionChoice, String> trimmed = new EnumMap<>(QuestionChoice.class);
        for (Map.Entry<QuestionChoice, String> entry : values.entrySet()) {
            String answer = entry.getValue();
            if (answer == null || answer.isBlank()) {
                throw new QuestionProblems.QuestionAnswersInvalidProblem();
            }
            trimmed.put(entry.getKey(), answer.trim());
        }
        values = Map.copyOf(trimmed);
    }

    public String text(QuestionChoice choice) {
        return values.get(choice);
    }
}
