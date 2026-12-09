package com.joutio.theme.domain.query;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

/**
 * Un signalement vu par l'administration de Joutio : le signalement tel que le voit l'équipe du sujet, plus le
 * signalant et l'auteur de la décision. Le pseudonyme se compose avec la ressource {@code profile}.
 */
@QueryModel
public record StaffQuestionReport(PlayerIdentifier reporterId, @Nullable PlayerIdentifier reviewedBy,
                                  TeamQuestionReport report) {

    public static StaffQuestionReport of(QuestionReport report) {
        return new StaffQuestionReport(report.reporterId(), report.reviewedBy(), TeamQuestionReport.of(report));
    }
}
