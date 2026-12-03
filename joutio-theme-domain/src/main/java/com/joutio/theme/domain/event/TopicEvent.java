package com.joutio.theme.domain.event;

import com.joutio.theme.domain.model.TopicDetails;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

public sealed interface TopicEvent {
    String topicId();

    /** Brouillon créé. */
    record TopicCreatedEvent(String topicId, String creatorId, TopicDetails details, Instant createdAt)
            implements TopicEvent {}

    /** Nom, descriptions, univers, visuels, titres ou badge modifiés : {@code details} dans leur nouvel état. */
    record TopicEditedEvent(String topicId, TopicDetails details, String requestedBy, Instant editedAt)
            implements TopicEvent {}

    /**
     * Le sujet change d'état : publié, repassé en brouillon, fermé ou rouvert par la modération.
     *
     * @param closed fermé par la modération : la publication est refusée jusqu'à la réouverture
     * @param reason motif d'un passage en brouillon ({@code AUTHOR_REQUEST}, {@code NOT_ENOUGH_QUESTIONS},
     *               {@code ACCOUNT_DELETION}) ou de la fermeture, communiqué à l'auteur (DSA art. 17)
     */
    record TopicStatusChangedEvent(
            String topicId,
            TopicStatus status,
            boolean closed,
            @Nullable String reason,
            String requestedBy,
            Instant changedAt)
            implements TopicEvent {}

    /** Brouillon supprimé par son créateur ; ses questions sont supprimées à la suite. */
    record TopicDeletedEvent(String topicId, String requestedBy, Instant deletedAt) implements TopicEvent {}

    /** Un membre entre dans l'équipe ou change de rôle. */
    record TopicMemberSetEvent(String topicId, String userId, TopicTeamRole role, String requestedBy, Instant occurredAt)
            implements TopicEvent {}

    /** Un membre quitte l'équipe. */
    record TopicMemberRemovedEvent(String topicId, String userId, String requestedBy, Instant occurredAt)
            implements TopicEvent {}

    /**
     * Notification : un sujet publié est repassé en brouillon après la suppression d'un compte. Publié sur le bus
     * d'événements par la suppression de compte ; il porte le propriétaire pour que notification n'ait aucune I/O.
     */
    record TopicUnpublishedAfterAccountDeletionEvent(
            String topicId,
            String ownerId,
            String deletedUserId,
            int remainingApprovedQuestions,
            Instant occurredAt)
            implements TopicEvent {}
}
