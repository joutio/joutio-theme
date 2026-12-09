package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.model.QuestionReportReason;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.domain.model.QuestionReportSnapshotSource;
import com.joutio.theme.domain.model.QuestionReportStatus;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Un signalement vu par l'équipe du sujet : jamais l'identité du signalant. */
@QueryModel
public record TeamQuestionReport(
        QuestionReportIdentifier reportId,
        List<QuestionReportReason> reasons,
        @Nullable String comment,
        Language language,
        Snapshot snapshot,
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

    public static TeamQuestionReport of(QuestionReport report) {
        List<QuestionReportReason> reasons = new ArrayList<>(report.reasons());
        reasons.sort(Comparator.naturalOrder());
        return new TeamQuestionReport(
                report.reportId(),
                reasons,
                report.comment(),
                report.language(),
                snapshot(report.snapshot()),
                report.status(),
                report.createdAt(),
                report.reviewedAt(),
                report.resolutionNote());
    }

    /** Du plus récent au plus ancien. */
    public static Comparator<QuestionReport> newestFirst() {
        return Comparator.comparing(QuestionReport::createdAt).reversed();
    }

    private static Snapshot snapshot(QuestionReportSnapshot snapshot) {
        List<Content> translations = new ArrayList<>();
        for (var entry : new TreeMap<>(snapshot.translations()).entrySet()) {
            translations.add(new Content(
                    Language.fromCode(entry.getKey()),
                    entry.getValue().text(),
                    answers(entry.getValue().answers())));
        }
        return new Snapshot(
                snapshot.questionText(),
                snapshot.imageUrl(),
                answers(snapshot.answers()),
                translations,
                snapshot.correctAnswer(),
                snapshot.language(),
                snapshot.source());
    }

    private static List<Answer> answers(@Nullable Map<String, String> answers) {
        List<Answer> result = new ArrayList<>();
        if (answers == null) {
            return result;
        }
        for (var entry : new TreeMap<>(answers).entrySet()) {
            result.add(new Answer(entry.getKey(), entry.getValue()));
        }
        return result;
    }
}
