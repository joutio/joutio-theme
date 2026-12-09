package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import lombok.Builder;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

/**
 * Une question, tenue par {@code QuestionProjection} depuis ses {@link QuestionEvent} ({@link #apply}). Un contenu par
 * langue, sans repli : le lecteur choisit sa langue. Motifs, notes et dates de modération servent à l'audit.
 *
 * @param version séquence du dernier fait appliqué
 */
@QueryModel
@Builder(toBuilder = true)
public record Question(
        QuestionIdentifier questionId,
        TopicIdentifier topicId,
        Map<Language, QuestionContent> contents,
        @Nullable String imageUrl,
        QuestionChoice correctAnswer,
        QuestionStatus status,
        @Nullable QuestionDifficulty difficulty,
        PlayerIdentifier creatorId,
        PlayerIdentifier updatedBy,
        Instant createdAt,
        Instant updatedAt,
        @Nullable String rejectionReason,
        @Nullable QuestionSuspensionReason suspensionReason,
        @Nullable String suspensionNote,
        @Nullable Instant suspendedAt,
        @Nullable PlayerIdentifier suspendedBy,
        @Nullable Instant reinstatedAt,
        @Nullable String archiveNote,
        @Nullable Instant archivedAt,
        @Nullable PlayerIdentifier archivedBy,
        @Nullable Instant restoredAt,
        long version
) {

    public Question {
        contents = contents == null ? Map.of() : Map.copyOf(contents);
    }

    /** La question à sa création, en attente. */
    public static Question created(QuestionEvent.QuestionCreatedEvent event, long version) {
        return Question.builder()
                .questionId(event.questionId())
                .topicId(event.topicId())
                .contents(event.contents())
                .imageUrl(event.imageUrl())
                .correctAnswer(event.correctAnswer())
                .status(QuestionStatus.PENDING)
                .creatorId(event.creatorId())
                .updatedBy(event.creatorId())
                .createdAt(event.createdAt())
                .updatedAt(event.createdAt())
                .version(version)
                .build();
    }

    /** La question après {@code event}, de séquence {@code version}. */
    public Question apply(QuestionEvent event, long version) {
        QuestionBuilder next = toBuilder().version(version);
        return switch (event) {
            case QuestionEvent.QuestionCreatedEvent created -> created(created, version);
            case QuestionEvent.QuestionContentUpdatedEvent updated -> next
                    .contents(withContent(updated.content()))
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case QuestionEvent.QuestionCorrectAnswerUpdatedEvent updated -> next
                    .correctAnswer(updated.correctAnswer())
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case QuestionEvent.QuestionImageUpdatedEvent updated -> next
                    .imageUrl(updated.imageUrl())
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case QuestionEvent.QuestionApprovedEvent approved -> next
                    .status(QuestionStatus.APPROVED)
                    .rejectionReason(null)
                    .updatedBy(approved.approvedBy())
                    .updatedAt(approved.approvedAt())
                    .build();
            case QuestionEvent.QuestionRejectedEvent rejected -> next
                    .status(QuestionStatus.REJECTED)
                    .rejectionReason(rejected.reason())
                    .updatedBy(rejected.rejectedBy())
                    .updatedAt(rejected.rejectedAt())
                    .build();
            case QuestionEvent.QuestionResubmittedEvent resubmitted -> next
                    .status(QuestionStatus.PENDING)
                    .updatedBy(resubmitted.resubmittedBy())
                    .updatedAt(resubmitted.resubmittedAt())
                    .build();
            case QuestionEvent.QuestionSuspendedEvent suspended -> next
                    .status(QuestionStatus.SUSPENDED)
                    .suspensionReason(suspended.reason())
                    .suspensionNote(suspended.note())
                    .suspendedAt(suspended.suspendedAt())
                    .suspendedBy(suspended.suspendedBy())
                    .updatedBy(suspended.suspendedBy())
                    .updatedAt(suspended.suspendedAt())
                    .build();
            case QuestionEvent.QuestionReinstatedEvent reinstated -> next
                    .status(QuestionStatus.APPROVED)
                    .reinstatedAt(reinstated.reinstatedAt())
                    .updatedBy(reinstated.reinstatedBy())
                    .updatedAt(reinstated.reinstatedAt())
                    .build();
            case QuestionEvent.QuestionArchivedEvent archived -> next
                    .status(QuestionStatus.ARCHIVED)
                    .archiveNote(archived.note())
                    .archivedAt(archived.archivedAt())
                    .archivedBy(archived.archivedBy())
                    .updatedBy(archived.archivedBy())
                    .updatedAt(archived.archivedAt())
                    .build();
            case QuestionEvent.QuestionRestoredEvent restored -> next
                    .status(QuestionStatus.PENDING)
                    .restoredAt(restored.restoredAt())
                    .updatedBy(restored.restoredBy())
                    .updatedAt(restored.restoredAt())
                    .build();
            case QuestionEvent.QuestionDifficultyUpdatedEvent updated -> next
                    .difficulty(updated.difficulty())
                    .build();
            case QuestionEvent.QuestionDeletedEvent deleted -> next
                    .updatedBy(deleted.deletedBy())
                    .updatedAt(deleted.deletedAt())
                    .build();
        };
    }

    public boolean suspended() {
        return status == QuestionStatus.SUSPENDED;
    }

    public boolean archived() {
        return status == QuestionStatus.ARCHIVED;
    }

    private Map<Language, QuestionContent> withContent(QuestionContent content) {
        Map<Language, QuestionContent> next = new EnumMap<>(Language.class);
        next.putAll(contents);
        next.put(content.language(), content);
        return next;
    }
}
