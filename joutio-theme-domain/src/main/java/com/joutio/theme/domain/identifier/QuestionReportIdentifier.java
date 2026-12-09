package com.joutio.theme.domain.identifier;

import com.joutio.microservice.core.domain.exception.IdentifierProblems;
import org.jmolecules.ddd.types.Identifier;

/** Identifiant d'un signalement de question. Jamais nul ni vide ; sérialisé comme sa valeur, {@link #toString()} sert au routage d'Axon. */
public record QuestionReportIdentifier(String value) implements Identifier {

    public QuestionReportIdentifier {
        IdentifierProblems.requireValue(value, QuestionReportIdentifier.class);
    }

    @Override
    public String toString() {
        return value;
    }
}
