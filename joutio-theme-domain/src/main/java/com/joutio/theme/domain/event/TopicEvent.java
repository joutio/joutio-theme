package com.joutio.theme.domain.event;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicUnpublishReason;
import org.jmolecules.event.types.DomainEvent;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Map;

/** Les faits d'un sujet ({@code TopicAggregate}) : un fait par champ modifié, seulement si la valeur change. */
public sealed interface TopicEvent extends DomainEvent {

    TopicIdentifier topicId();

    /** Brouillon créé ; son créateur est le premier membre de l'équipe. */
    record TopicCreatedEvent(
            TopicIdentifier topicId,
            PlayerIdentifier creatorId,
            Map<Language, String> names,
            Map<Language, String> descriptions,
            TopicCategory category,
            @Nullable String imageUrl,
            @Nullable String pictogramUrl,
            Map<Language, Map<String, String>> titles,
            boolean official,
            Instant createdAt) implements TopicEvent {
    }

    record TopicNameUpdatedEvent(
            TopicIdentifier topicId,
            Language language,
            String name,
            PlayerIdentifier updatedBy,
            Instant updatedAt) implements TopicEvent {
    }

    /** {@code description} nulle : la description de la langue est effacée. */
    record TopicDescriptionUpdatedEvent(
            TopicIdentifier topicId,
            Language language,
            @Nullable String description,
            PlayerIdentifier updatedBy,
            Instant updatedAt) implements TopicEvent {
    }

    record TopicCategoryUpdatedEvent(
            TopicIdentifier topicId,
            TopicCategory category,
            PlayerIdentifier updatedBy,
            Instant updatedAt) implements TopicEvent {
    }

    record TopicImageUpdatedEvent(
            TopicIdentifier topicId,
            @Nullable String imageUrl,
            PlayerIdentifier updatedBy,
            Instant updatedAt) implements TopicEvent {
    }

    record TopicBannerUpdatedEvent(
            TopicIdentifier topicId,
            @Nullable String bannerUrl,
            PlayerIdentifier updatedBy,
            Instant updatedAt) implements TopicEvent {
    }

    record TopicPictogramUpdatedEvent(
            TopicIdentifier topicId,
            @Nullable String pictogramUrl,
            PlayerIdentifier updatedBy,
            Instant updatedAt) implements TopicEvent {
    }

    /** Les titres d'une langue, par palier ; vide, la langue n'a plus de titre. */
    record TopicTitlesUpdatedEvent(
            TopicIdentifier topicId,
            Language language,
            Map<String, String> titles,
            PlayerIdentifier updatedBy,
            Instant updatedAt) implements TopicEvent {
    }

    record TopicOfficialUpdatedEvent(
            TopicIdentifier topicId,
            boolean official,
            PlayerIdentifier updatedBy,
            Instant updatedAt) implements TopicEvent {
    }

    record TopicPublishedEvent(
            TopicIdentifier topicId,
            PlayerIdentifier publishedBy,
            Instant publishedAt) implements TopicEvent {
    }

    /**
     * Le sujet publié repasse en brouillon. Il porte son créateur et ses questions jouables restantes : notification
     * prévient le créateur sans lecture.
     */
    record TopicUnpublishedEvent(
            TopicIdentifier topicId,
            PlayerIdentifier creatorId,
            TopicUnpublishReason reason,
            int playableQuestions,
            PlayerIdentifier unpublishedBy,
            Instant unpublishedAt) implements TopicEvent {
    }

    /** Fermé par la modération : brouillon, publication bloquée ; {@code reason} est communiqué au créateur. */
    record TopicClosedEvent(
            TopicIdentifier topicId,
            String reason,
            PlayerIdentifier closedBy,
            Instant closedAt) implements TopicEvent {
    }

    /** Rouvert par la modération ; il reste brouillon. */
    record TopicReopenedEvent(
            TopicIdentifier topicId,
            PlayerIdentifier reopenedBy,
            Instant reopenedAt) implements TopicEvent {
    }

    /** Brouillon supprimé ; ses questions sont supprimées à la suite. */
    record TopicDeletedEvent(
            TopicIdentifier topicId,
            PlayerIdentifier deletedBy,
            Instant deletedAt) implements TopicEvent {
    }

    record TopicMemberAddedEvent(
            TopicIdentifier topicId,
            PlayerIdentifier memberId,
            TopicTeamRole role,
            PlayerIdentifier addedBy,
            Instant addedAt) implements TopicEvent {
    }

    record TopicMemberRoleUpdatedEvent(
            TopicIdentifier topicId,
            PlayerIdentifier memberId,
            TopicTeamRole role,
            PlayerIdentifier updatedBy,
            Instant updatedAt) implements TopicEvent {
    }

    record TopicMemberRemovedEvent(
            TopicIdentifier topicId,
            PlayerIdentifier memberId,
            PlayerIdentifier removedBy,
            Instant removedAt) implements TopicEvent {
    }
}
