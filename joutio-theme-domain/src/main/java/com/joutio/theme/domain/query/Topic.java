package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import lombok.Builder;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Un sujet, servi par {@code GetTopicQuery} puis tenu à jour par ses {@link TopicEvent} : la projection et le client
 * appliquent les mêmes faits ({@link #apply}). Modèle de lecture : c'est {@code TopicAggregate} qui décide.
 *
 * @param titles       titres personnalisés par langue puis palier, vide sans titre
 * @param closed       fermé par la modération : brouillon dont la publication est bloquée jusqu'à la réouverture
 * @param closedReason motif de la fermeture, communiqué au créateur (DSA art. 17)
 * @param members      l'équipe, créateur compris
 * @param version      séquence du dernier fait appliqué
 */
@QueryModel
@Builder(toBuilder = true)
public record Topic(
        TopicIdentifier topicId,
        Map<Language, String> names,
        Map<Language, String> descriptions,
        TopicCategory category,
        TopicStatus status,
        PlayerIdentifier creatorId,
        PlayerIdentifier updatedBy,
        @Nullable String imageUrl,
        @Nullable String bannerUrl,
        @Nullable String pictogramUrl,
        Map<Language, Map<String, String>> titles,
        Instant createdAt,
        Instant updatedAt,
        boolean official,
        boolean closed,
        @Nullable String closedReason,
        List<TopicMember> members,
        long version
) {

    public Topic {
        names = names == null ? Map.of() : Map.copyOf(names);
        descriptions = descriptions == null ? Map.of() : Map.copyOf(descriptions);
        titles = titles == null ? Map.of() : Map.copyOf(titles);
        members = members == null ? List.of() : List.copyOf(members);
    }

    /** Le sujet à sa création : un brouillon dont le créateur est le seul membre. */
    public static Topic created(TopicEvent.TopicCreatedEvent event, long version) {
        TopicMember creator = new TopicMember(event.creatorId(), TopicTeamRole.CREATOR);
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
                .members(List.of(creator))
                .version(version)
                .build();
    }

    /** Le sujet après {@code event}, de séquence {@code version}. */
    public Topic apply(TopicEvent event, long version) {
        TopicBuilder next = toBuilder().version(version);
        return switch (event) {
            case TopicEvent.TopicCreatedEvent created -> created(created, version);
            case TopicEvent.TopicNameUpdatedEvent updated -> next
                    .names(with(names, updated.language(), updated.name()))
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case TopicEvent.TopicDescriptionUpdatedEvent updated -> next
                    .descriptions(with(descriptions, updated.language(), updated.description()))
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
                    .titles(withTitles(updated.language(), updated.titles()))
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
                    .members(withMember(added.memberId(), added.role()))
                    .updatedBy(added.addedBy())
                    .updatedAt(added.addedAt())
                    .build();
            case TopicEvent.TopicMemberRoleUpdatedEvent updated -> next
                    .members(withMember(updated.memberId(), updated.role()))
                    .updatedBy(updated.updatedBy())
                    .updatedAt(updated.updatedAt())
                    .build();
            case TopicEvent.TopicMemberRemovedEvent removed -> next
                    .members(withoutMember(removed.memberId()))
                    .updatedBy(removed.removedBy())
                    .updatedAt(removed.removedAt())
                    .build();
        };
    }

    /** Le rôle du joueur dans l'équipe, {@code null} s'il n'en est pas. */
    public @Nullable TopicTeamRole roleOf(PlayerIdentifier playerId) {
        for (TopicMember member : members) {
            if (member.memberId().equals(playerId)) {
                return member.role();
            }
        }
        return null;
    }

    private static Map<Language, String> with(Map<Language, String> values, Language language,
                                              @Nullable String value) {
        Map<Language, String> next = new EnumMap<>(Language.class);
        next.putAll(values);
        if (value == null) {
            next.remove(language);
        } else {
            next.put(language, value);
        }
        return next;
    }

    private Map<Language, Map<String, String>> withTitles(Language language, Map<String, String> labels) {
        Map<Language, Map<String, String>> next = new EnumMap<>(Language.class);
        next.putAll(titles);
        if (labels.isEmpty()) {
            next.remove(language);
        } else {
            next.put(language, labels);
        }
        return next;
    }

    private List<TopicMember> withMember(PlayerIdentifier memberId, TopicTeamRole role) {
        List<TopicMember> next = withoutMember(memberId);
        next.add(new TopicMember(memberId, role));
        return next;
    }

    private List<TopicMember> withoutMember(PlayerIdentifier memberId) {
        List<TopicMember> next = new ArrayList<>();
        for (TopicMember member : members) {
            if (!member.memberId().equals(memberId)) {
                next.add(member);
            }
        }
        return next;
    }
}
