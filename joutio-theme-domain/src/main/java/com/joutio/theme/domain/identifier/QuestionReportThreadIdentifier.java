package com.joutio.theme.domain.identifier;

import com.joutio.microservice.core.domain.exception.IdentifierProblems;
import org.jmolecules.ddd.types.Identifier;
import org.jspecify.annotations.NonNull;

/** Identifiant du fil des signalements d'une question ({@code reports:<question>}), unique dans l'event store. Jamais nul ni vide ; sérialisé comme sa valeur, {@link #toString()} sert au routage d'Axon. */
public record QuestionReportThreadIdentifier(String value) implements Identifier {

    public QuestionReportThreadIdentifier {
        IdentifierProblems.requireValue(value, QuestionReportThreadIdentifier.class);
    }

    public static QuestionReportThreadIdentifier of(QuestionIdentifier questionId) {
        return new QuestionReportThreadIdentifier("reports:" + questionId.value());
    }

    @NonNull
    @Override
    public String toString() {
        return value;
    }
}
