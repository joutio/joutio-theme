package com.joutio.theme.domain.model;

import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Une question de la file des signalements d'un sujet : la question actuelle, ses signalements <b>ouverts</b> du plus
 * récent au plus ancien, et le résumé des signalements clos.
 *
 * @param history {@code null} si aucun signalement n'a été clos
 */
public record ReportedQuestionResponse(
        QuestionEditorResponse question,
        List<QuestionReportResponse> reports,
        @Nullable History history) {

    /** Signalements clos de la question : nombre, dernière issue et sa date. */
    public record History(int closedCount, QuestionReportStatus lastStatus, Instant lastReviewedAt) {
    }

    /** L'entrée de la question, {@code null} si elle n'a aucun signalement ouvert. */
    public static @Nullable ReportedQuestionResponse of(Question question, List<QuestionReport> reports) {
        List<QuestionReport> open = reports.stream().filter(QuestionReport::open).toList();
        if (open.isEmpty()) {
            return null;
        }
        List<QuestionReport> closed = reports.stream()
                .filter(report -> !report.open() && report.reviewedAt() != null)
                .sorted(Comparator.comparing(QuestionReport::reviewedAt).reversed())
                .toList();
        Instant lastReportedAt = reports.stream().map(QuestionReport::createdAt).filter(Objects::nonNull)
                .max(Instant::compareTo).orElse(null);
        return new ReportedQuestionResponse(
                QuestionEditorResponse.of(question,
                        new QuestionReportCount(question.questionId(), open.size(), reports.size(), lastReportedAt)),
                open.stream().sorted(QuestionReportResponse.newestFirst()).map(QuestionReportResponse::of).toList(),
                closed.isEmpty() ? null
                        : new History(closed.size(), closed.getFirst().status(), closed.getFirst().reviewedAt()));
    }

    /** Date du signalement ouvert le plus récent : l'ordre de la file. */
    public Instant lastOpenReportAt() {
        return reports.getFirst().createdAt();
    }
}
