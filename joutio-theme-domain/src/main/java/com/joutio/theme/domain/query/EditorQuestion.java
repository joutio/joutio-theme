package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Une question vue par l'équipe de son sujet et par la console : contenus par langue, bonne réponse, modération et
 * compteurs de signalements.
 */
@QueryModel
public record EditorQuestion(
        QuestionIdentifier questionId,
        TopicIdentifier topicId,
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
        Instant updatedAt,
        PlayerIdentifier creatorId,
        @Nullable String rejectionReason) {

    /** {@code imageAlt} : description de l'image dans cette langue, {@code null} si absente. */
    public record Content(Language language, String text, List<Answer> answers, @Nullable String imageAlt) {
    }

    public record Answer(QuestionChoice choice, String text) {
    }

    public static EditorQuestion of(Question question, QuestionReportCount reports) {
        return new EditorQuestion(
                question.questionId(),
                question.topicId(),
                contents(question.contents()),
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

    private static List<Content> contents(Map<Language, QuestionContent> contents) {
        List<Content> result = new ArrayList<>();
        for (QuestionContent content : new TreeMap<>(contents).values()) {
            List<Answer> answers = new ArrayList<>();
            for (var answer : new TreeMap<>(content.answers()).entrySet()) {
                answers.add(new Answer(answer.getKey(), answer.getValue()));
            }
            result.add(new Content(content.language(), content.text(), answers, content.imageAlt()));
        }
        return result;
    }
}
