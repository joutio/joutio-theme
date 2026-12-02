package com.joutio.theme.domain.model;

import org.jspecify.annotations.Nullable;

/**
 * Un signalement vu par l'administration de Joutio : le signalement tel que le voit l'équipe du sujet, plus le
 * signalant et l'auteur de la décision. Le pseudonyme se compose avec la ressource {@code profile}.
 */
public record StaffQuestionReportResponse(
        String reporterId,
        @Nullable String reviewedBy,
        QuestionReportResponse report
) {

    public static StaffQuestionReportResponse of(QuestionReport report) {
        return new StaffQuestionReportResponse(report.reporterId(), report.reviewedBy(), QuestionReportResponse.of(report));
    }
}
