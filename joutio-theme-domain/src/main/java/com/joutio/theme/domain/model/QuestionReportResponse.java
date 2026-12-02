package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Un signalement vu par l'équipe du sujet : jamais l'identité du signalant. */
public record QuestionReportResponse(
        String reportId,
        List<QuestionReportReason> reasons,
        @Nullable String comment,
        @Nullable Language language,
        @Nullable Snapshot snapshot,
        QuestionReportStatus status,
        Instant createdAt,
        @Nullable Instant reviewedAt,
        @Nullable String resolutionNote) {

    /** La question telle qu'elle était au moment du signalement. */
    public record Snapshot(
            @Nullable String questionText,
            @Nullable String imageUrl,
            List<Answer> answers,
            List<Content> translations,
            @Nullable String correctAnswer,
            @Nullable String language,
            @Nullable QuestionReportSnapshotSource source) {
    }

    public record Answer(String choice, String text) {
    }

    public record Content(Language language, String text, List<Answer> answers) {
    }

    public static QuestionReportResponse of(QuestionReport report) {
        return new QuestionReportResponse(
                report.reportId(),
                report.reasons().stream().sorted().toList(),
                report.comment(),
                report.language(),
                snapshot(report.snapshot()),
                report.status(),
                report.createdAt(),
                report.reviewedAt(),
                report.resolutionNote());
    }

    private static @Nullable Snapshot snapshot(@Nullable QuestionReportSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        return new Snapshot(
                snapshot.questionText(),
                snapshot.imageUrl(),
                answers(snapshot.answers()),
                snapshot.translations().entrySet().stream()
                        .sorted(Map.Entry.comparingByKey())
                        .map(entry -> new Content(Language.fromCode(entry.getKey()), entry.getValue().text(),
                                answers(entry.getValue().answers())))
                        .toList(),
                snapshot.correctAnswer(),
                snapshot.language(),
                snapshot.source());
    }

    private static List<Answer> answers(@Nullable Map<String, String> answers) {
        return answers == null ? List.of() : answers.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new Answer(entry.getKey(), entry.getValue()))
                .toList();
    }

    static Comparator<QuestionReport> newestFirst() {
        return Comparator.comparing(QuestionReport::createdAt, Comparator.nullsLast(Comparator.reverseOrder()));
    }
}
