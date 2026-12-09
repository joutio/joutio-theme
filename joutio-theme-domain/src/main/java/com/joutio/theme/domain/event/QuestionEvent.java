package com.joutio.theme.domain.event;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import org.jmolecules.event.types.DomainEvent;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Les faits d'une question ({@code QuestionAggregate}) : un fait par champ modifié, un par transition de statut.
 * Chacun porte le sujet, que les lectures du sujet comptent.
 */
public sealed interface QuestionEvent extends DomainEvent {

    QuestionIdentifier questionId();

    TopicIdentifier topicId();

    /** Question ajoutée au sujet, en attente. */
    record QuestionCreatedEvent(
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            QuestionContents contents,
            QuestionChoice correctAnswer,
            @Nullable MediaUrl imageUrl,
            PlayerIdentifier creatorId,
            Instant createdAt) implements QuestionEvent {
    }

    /** Le contenu d'une langue, ajouté ou modifié. */
    record QuestionContentUpdatedEvent(
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            QuestionContent content,
            PlayerIdentifier updatedBy,
            Instant updatedAt) implements QuestionEvent {
    }

    record QuestionCorrectAnswerUpdatedEvent(
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            QuestionChoice correctAnswer,
            PlayerIdentifier updatedBy,
            Instant updatedAt) implements QuestionEvent {
    }

    /** {@code imageUrl} nulle : l'illustration est effacée. */
    record QuestionImageUpdatedEvent(
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            @Nullable MediaUrl imageUrl,
            PlayerIdentifier updatedBy,
            Instant updatedAt) implements QuestionEvent {
    }

    record QuestionApprovedEvent(
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            PlayerIdentifier approvedBy,
            Instant approvedAt) implements QuestionEvent {
    }

    record QuestionRejectedEvent(
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            ModerationNote reason,
            PlayerIdentifier rejectedBy,
            Instant rejectedAt) implements QuestionEvent {
    }

    record QuestionResubmittedEvent(
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            PlayerIdentifier resubmittedBy,
            Instant resubmittedAt) implements QuestionEvent {
    }

    record QuestionSuspendedEvent(
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            QuestionSuspensionReason reason,
            @Nullable ModerationNote note,
            PlayerIdentifier suspendedBy,
            Instant suspendedAt) implements QuestionEvent {
    }

    record QuestionReinstatedEvent(
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            @Nullable ModerationNote note,
            PlayerIdentifier reinstatedBy,
            Instant reinstatedAt) implements QuestionEvent {
    }

    record QuestionArchivedEvent(
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            @Nullable ModerationNote note,
            PlayerIdentifier archivedBy,
            Instant archivedAt) implements QuestionEvent {
    }

    record QuestionRestoredEvent(
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            @Nullable ModerationNote note,
            PlayerIdentifier restoredBy,
            Instant restoredAt) implements QuestionEvent {
    }

    /** Difficulté calculée depuis les réponses. */
    record QuestionDifficultyUpdatedEvent(
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            QuestionDifficulty difficulty,
            Instant updatedAt) implements QuestionEvent {
    }

    /** Question supprimée ; les questions figées des parties gardent leur contenu. */
    record QuestionDeletedEvent(
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            PlayerIdentifier deletedBy,
            Instant deletedAt) implements QuestionEvent {
    }
}
