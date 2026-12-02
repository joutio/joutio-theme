package com.joutio.theme.domain.event;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Map;

public interface QuestionEvent {
    String questionId();

    /** Question ajoutée au sujet, en attente. */
    record QuestionCreatedEvent(
            String questionId,
            String topicId,
            Map<Language, QuestionContent> contents,
            QuestionChoice correctAnswer,
            @Nullable String imageUrl,
            String creatorId,
            Instant createdAt)
            implements QuestionEvent {}

    /** Contenus, bonne réponse ou illustration modifiés : les trois dans leur nouvel état. */
    record QuestionEditedEvent(
            String questionId,
            String topicId,
            Map<Language, QuestionContent> contents,
            QuestionChoice correctAnswer,
            @Nullable String imageUrl,
            String updatedBy,
            Instant editedAt)
            implements QuestionEvent {}

    /**
     * La question change de statut.
     *
     * @param reason           motif d'un rejet
     * @param suspensionReason motif d'une suspension
     * @param note             note de modération (suspension, réactivation, archivage, restauration)
     */
    record QuestionStatusChangedEvent(
            String questionId,
            String topicId,
            QuestionStatus status,
            QuestionStatus previousStatus,
            @Nullable String reason,
            @Nullable QuestionSuspensionReason suspensionReason,
            @Nullable String note,
            String requestedBy,
            Instant changedAt)
            implements QuestionEvent {}

    /** Difficulté calculée depuis les réponses. */
    record QuestionDifficultyUpdatedEvent(String questionId, QuestionDifficulty difficulty, Instant updatedAt)
            implements QuestionEvent {}

    record QuestionDeletedEvent(String questionId, String topicId, String requestedBy, Instant deletedAt)
            implements QuestionEvent {}
}
