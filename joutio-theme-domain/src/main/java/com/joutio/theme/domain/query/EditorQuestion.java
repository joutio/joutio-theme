package com.joutio.theme.domain.query;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Une question vue par l'équipe de son sujet et par la console : contenus par langue, bonne réponse, modération et
 * compteurs de signalements.
 */
@QueryModel
public record EditorQuestion(
        QuestionIdentifier questionId,
        TopicIdentifier topicId,
        QuestionContents contents,
        QuestionChoice correctAnswer,
        @Nullable MediaUrl imageUrl,
        QuestionStatus status,
        @Nullable QuestionDifficulty difficulty,
        boolean suspended,
        @Nullable QuestionSuspensionReason suspensionReason,
        @Nullable ModerationNote suspensionNote,
        @Nullable Instant suspendedAt,
        @Nullable Instant reinstatedAt,
        boolean archived,
        @Nullable ModerationNote archiveNote,
        @Nullable Instant archivedAt,
        @Nullable Instant restoredAt,
        int openReportCount,
        int totalReportCount,
        @Nullable Instant lastReportedAt,
        Instant createdAt,
        Instant updatedAt,
        PlayerIdentifier creatorId,
        @Nullable ModerationNote rejectionReason) {

    public static EditorQuestion of(Question question, QuestionReportCount reports) {
        return new EditorQuestion(
                question.questionId(),
                question.topicId(),
                question.contents(),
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
                reports.openReports(),
                reports.totalReports(),
                reports.lastReportedAt(),
                question.createdAt(),
                question.updatedAt(),
                question.creatorId(),
                question.rejectionReason());
    }
}
