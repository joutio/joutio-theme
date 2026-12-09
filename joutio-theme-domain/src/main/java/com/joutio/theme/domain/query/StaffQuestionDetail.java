package com.joutio.theme.domain.query;

import org.jmolecules.architecture.cqrs.QueryModel;

import java.util.ArrayList;
import java.util.List;

/** Détail d'une question pour la console : la question, ses compteurs, et tous ses signalements, du plus récent. */
@QueryModel
public record StaffQuestionDetail(EditorQuestion question, List<StaffQuestionReport> reports) {

    public StaffQuestionDetail {
        reports = List.copyOf(reports);
    }

    public static StaffQuestionDetail of(Question question, QuestionReportCount count, List<QuestionReport> reports) {
        List<QuestionReport> sorted = new ArrayList<>(reports);
        sorted.sort(TeamQuestionReport.newestFirst());
        List<StaffQuestionReport> seen = new ArrayList<>();
        for (QuestionReport report : sorted) {
            seen.add(StaffQuestionReport.of(report));
        }
        return new StaffQuestionDetail(EditorQuestion.of(question, count), seen);
    }
}
