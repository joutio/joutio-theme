package com.joutio.theme.domain.model;

import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Le fil des signalements d'une question ({@code QuestionReportThreadAggregate}), vu par l'équipe du sujet : jamais
 * l'identité des signalants.
 *
 * @param reports tous les signalements de la question, ouverts et clos, du plus récent au plus ancien
 * @param version séquence du dernier événement du fil appliqué
 */
public record QuestionReportThread(String questionId, String topicId, List<QuestionReportResponse> reports,
                                   long version) {

    public QuestionReportThread {
        reports = List.copyOf(reports);
    }

    /** Le fil formé par les signalements de la question, {@code null} sans signalement. */
    public static @Nullable QuestionReportThread of(List<QuestionReport> reports) {
        if (reports.isEmpty()) {
            return null;
        }
        QuestionReport first = reports.getFirst();
        return new QuestionReportThread(first.questionId(), first.topicId(),
                reports.stream().sorted(QuestionReportResponse.newestFirst()).map(QuestionReportResponse::of).toList(),
                reports.stream().mapToLong(QuestionReport::version).max().orElse(0));
    }

    /** Au moins un signalement ouvert : la question est dans la file de l'équipe. */
    public boolean open() {
        return reports.stream().anyMatch(report -> report.status() == QuestionReportStatus.OPEN);
    }
}
