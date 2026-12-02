package com.joutio.theme.domain.model;

import java.util.Comparator;
import java.util.List;

/** Détail admin d'une question : la question, ses compteurs, et tous ses signalements, du plus récent au plus ancien. */
public record AdminQuestionDetailResponse(
        QuestionEditorResponse question,
        List<StaffQuestionReportResponse> reports
) {

    public AdminQuestionDetailResponse {
        reports = reports == null ? List.of() : List.copyOf(reports);
    }

    public static AdminQuestionDetailResponse of(Question question, List<QuestionReport> reports) {
        int open = (int) reports.stream().filter(QuestionReport::open).count();
        var last = reports.stream().map(QuestionReport::createdAt).filter(java.util.Objects::nonNull)
                .max(Comparator.naturalOrder()).orElse(null);
        return new AdminQuestionDetailResponse(
                QuestionEditorResponse.of(question,
                        new QuestionReportCount(question.questionId(), open, reports.size(), last)),
                reports.stream().sorted(QuestionReportResponse.newestFirst())
                        .map(StaffQuestionReportResponse::of).toList());
    }
}
