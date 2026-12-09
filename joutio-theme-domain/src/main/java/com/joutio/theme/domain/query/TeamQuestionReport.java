package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.QuestionReportReasons;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.model.ReportComment;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Comparator;

/** Un signalement vu par l'équipe du sujet : jamais l'identité du signalant. */
@QueryModel
public record TeamQuestionReport(
        QuestionReportIdentifier reportId,
        QuestionReportReasons reasons,
        @Nullable ReportComment comment,
        Language language,
        QuestionReportSnapshot snapshot,
        QuestionReportStatus status,
        Instant createdAt,
        @Nullable Instant reviewedAt,
        @Nullable ModerationNote resolutionNote) {

    public static TeamQuestionReport of(QuestionReport report) {
        return new TeamQuestionReport(
                report.reportId(),
                report.reasons(),
                report.comment(),
                report.language(),
                report.snapshot(),
                report.status(),
                report.createdAt(),
                report.reviewedAt(),
                report.resolutionNote());
    }

    /** Du plus récent au plus ancien. */
    public static Comparator<QuestionReport> newestFirst() {
        return Comparator.comparing(QuestionReport::createdAt).reversed();
    }
}
