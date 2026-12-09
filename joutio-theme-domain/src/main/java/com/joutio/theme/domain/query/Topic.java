package com.joutio.theme.domain.query;

import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDescriptions;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeam;
import com.joutio.theme.domain.model.TopicTitles;
import lombok.Builder;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Un sujet, servi par {@code GetTopicQuery} puis tenu à jour par ses {@link TopicEvent} : la projection et le client
 * appliquent les mêmes faits ({@link #apply}). Modèle de lecture : c'est {@code TopicAggregate} qui décide.
 *
 * @param closed       fermé par la modération : brouillon dont la publication est bloquée jusqu'à la réouverture
 * @param closedReason motif de la fermeture, communiqué au créateur (DSA art. 17)
 * @param team         l'équipe, créateur compris
 * @param version      séquence du dernier fait appliqué
 */
@QueryModel
@Builder(toBuilder = true)
public record Topic(
        TopicIdentifier topicId,
        TopicNames names,
        TopicDescriptions descriptions,
        TopicCategory category,
        TopicStatus status,
        PlayerIdentifier creatorId,
        PlayerIdentifier updatedBy,
        @Nullable MediaUrl imageUrl,
        @Nullable MediaUrl bannerUrl,
        @Nullable MediaUrl pictogramUrl,
        TopicTitles titles,
        Instant createdAt,
        Instant updatedAt,
        boolean official,
        boolean closed,
        @Nullable ModerationNote closedReason,
        TopicTeam team,
        long version
) {

    /** Le sujet à sa création : un brouillon dont le créateur est le seul membre. */
    public static Topic created(TopicEvent.TopicCreatedEvent event, long version) {
        return Topic.builder()
                .topicId(event.topicId())
                .names(event.names())
                .descriptions(event.descriptions())
                .category(event.category())
                .status(TopicStatus.DRAFT)
                .creatorId(event.creatorId())
                .updatedBy(event.creatorId())
                .imageUrl(event.imageUrl())
                .pictogramUrl(event.pictogramUrl())
                .titles(event.titles())
                .createdAt(event.createdAt())
                .updatedAt(event.createdAt())
                .official(event.official())
                .team(TopicTeam.createdBy(event.creatorId()))
                .version(version)
                .build();
    }

    /** Le sujet après {@code event}, de séquence {@code version}. */
    public Topic apply(TopicEvent event, long version) {
        TopicBuilder next = toBuilder().version(version);
        return switch (event) {
            case TopicEvent.TopicCreatedEvent created -> created(created, version);
            case TopicEvent.TopicNameUpdatedEvent updated -> next
                    .names(names.with(updated.language(), updated.name()))
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case TopicEvent.TopicDescriptionUpdatedEvent updated -> next
                    .descriptions(descriptions.with(updated.language(), updated.description()))
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case TopicEvent.TopicCategoryUpdatedEvent updated -> next
                    .category(updated.category())
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case TopicEvent.TopicImageUpdatedEvent updated -> next
                    .imageUrl(updated.imageUrl())
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case TopicEvent.TopicBannerUpdatedEvent updated -> next
                    .bannerUrl(updated.bannerUrl())
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case TopicEvent.TopicPictogramUpdatedEvent updated -> next
                    .pictogramUrl(updated.pictogramUrl())
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case TopicEvent.TopicTitlesUpdatedEvent updated -> next
                    .titles(titles.with(updated.language(), updated.titles()))
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case TopicEvent.TopicOfficialUpdatedEvent updated -> next
                    .official(updated.official())
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case TopicEvent.TopicPublishedEvent published -> next
                    .status(TopicStatus.PUBLISHED)
                    .updatedBy(published.publishedBy())
                    .updatedAt(published.publishedAt())
                    .build();
            case TopicEvent.TopicUnpublishedEvent unpublished -> next
                    .status(TopicStatus.DRAFT)
                    .updatedBy(unpublished.unpublishedBy())
                    .updatedAt(unpublished.unpublishedAt())
                    .build();
            case TopicEvent.TopicClosedEvent closedEvent -> next
                    .status(TopicStatus.DRAFT)
                    .closed(true)
                    .closedReason(closedEvent.reason())
                    .updatedBy(closedEvent.closedBy())
                    .updatedAt(closedEvent.closedAt())
                    .build();
            case TopicEvent.TopicReopenedEvent reopened -> next
                    .closed(false)
                    .closedReason(null)
                    .updatedBy(reopened.reopenedBy())
                    .updatedAt(reopened.reopenedAt())
                    .build();
            case TopicEvent.TopicDeletedEvent deleted -> next
                    .updatedBy(deleted.deletedBy())
                    .updatedAt(deleted.deletedAt())
                    .build();
            case TopicEvent.TopicMemberAddedEvent added -> next
                    .team(team.with(added.memberId(), added.role()))
                    .updatedBy(added.addedBy())
                    .updatedAt(added.addedAt())
                    .build();
            case TopicEvent.TopicMemberRoleUpdatedEvent updated -> next
                    .team(team.with(updated.memberId(), updated.role()))
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case TopicEvent.TopicMemberRemovedEvent removed -> next
                    .team(team.without(removed.memberId()))
                    .updatedBy(removed.removedBy())
                    .updatedAt(removed.removedAt())
                    .build();
        };
    }
}
