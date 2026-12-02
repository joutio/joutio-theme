package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Une question vue par l'équipe de son sujet : contenus par langue, bonne réponse, modération, suspension, archivage
 * et compteurs de signalements.
 */
public record QuestionEditorResponse(
        String questionId,
        String topicId,
        List<Content> contents,
        QuestionChoice correctAnswer,
        @Nullable String imageUrl,
        QuestionStatus status,
        @Nullable QuestionDifficulty difficulty,
        boolean suspended,
        @Nullable QuestionSuspensionReason suspensionReason,
        @Nullable String suspensionNote,
        @Nullable Instant suspendedAt,
        @Nullable Instant reinstatedAt,
        boolean archived,
        @Nullable String archiveNote,
        @Nullable Instant archivedAt,
        @Nullable Instant restoredAt,
        int openReportCount,
        int totalReportCount,
        @Nullable Instant lastReportedAt,
        Instant createdAt,
        @Nullable Instant updatedAt,
        String creatorId,
        @Nullable String rejectionReason) {

    /** {@code imageAlt} : description de l'image dans cette langue, {@code null} si absente. */
    public record Content(Language language, String text, List<Answer> answers, @Nullable String imageAlt) {
    }

    public record Answer(QuestionChoice choice, String text) {
    }

    public static QuestionEditorResponse of(Question question, @Nullable QuestionReportCount reportCount) {
        List<Content> contents = question.contents().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new Content(entry.getKey(), entry.getValue().text(),
                        entry.getValue().answers().entrySet().stream()
                                .sorted(Map.Entry.comparingByKey())
                                .map(answer -> new Answer(answer.getKey(), answer.getValue()))
                                .toList(),
                        entry.getValue().imageAlt()))
                .toList();
        return new QuestionEditorResponse(
                question.questionId(),
                question.topicId(),
                contents,
                question.correctAnswer(),
                question.imageUrl(),
                question.status(),
                question.difficulty(),
                question.suspended(),
                question.suspensionReason(),
                question.suspensionNote(),
                question.suspendedAt(),
                question.reinstatedAt(),
                question.archived(),
                question.archiveNote(),
                question.archivedAt(),
                question.restoredAt(),
                reportCount == null ? 0 : reportCount.openCount(),
                reportCount == null ? 0 : reportCount.totalCount(),
                reportCount == null ? null : reportCount.lastReportedAt(),
                question.createdAt(),
                question.updatedAt(),
                question.creatorId(),
                question.rejectionReason());
    }
}
