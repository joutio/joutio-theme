package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.event.TopicEvent;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Modèle domaine d'un thème multilingue : un nom par langue disponible ({@link #names()}),
 * sans langue source explicite. Le repli de lecture est déterministe, identique aux questions :
 * langue demandée, puis français, puis anglais, puis premier nom disponible.
 */
@Builder(toBuilder = true)
public record Topic(
        String topicId,
        Map<Language, String> names,
        /** Description par langue, vide sans description. */
        Map<Language, String> descriptions,
        TopicCategory category,
        TopicStatus status,
        String creatorId,
        String updatedBy,
        @Nullable String imageUrl,
        @Nullable String bannerUrl,
        /** Pictogramme carré de la tuile du catalogue (`TopicTile`), ou `null` : repli sur la vignette. */
        @Nullable String pictogramUrl,
        /** Titres personnalisés par langue puis palier (ex. « Maréchal d'Empire »), vide sans titre. */
        Map<Language, Map<String, String>> titles,
        Instant createdAt,
        Instant updatedAt,
        /** Badge « Officiel » : sujet éditorial de Joutio, posé par un administrateur. */
        boolean official,
        /** Fermé par la modération : brouillon dont la publication est bloquée jusqu'à réouverture. */
        boolean closed,
        /** Motif de la fermeture, communiqué à l'auteur (DSA art. 17), ou {@code null}. */
        @Nullable String closedReason,
        /** L'équipe : chaque membre et son rôle, créateur compris. */
        Map<String, TopicTeamRole> members,
        /** Séquence du dernier événement de {@code TopicAggregate} appliqué. */
        long version
) {

    /** Le sujet à sa création : un brouillon dont le créateur est le seul membre. */
    public static Topic created(TopicEvent.TopicCreatedEvent event, long version) {
        return withDetails(Topic.builder(), event.details())
                .topicId(event.topicId())
                .status(TopicStatus.DRAFT)
                .creatorId(event.creatorId())
                .updatedBy(event.creatorId())
                .createdAt(event.createdAt())
                .updatedAt(event.createdAt())
                .members(Map.of(event.creatorId(), TopicTeamRole.CREATOR))
                .version(version)
                .build();
    }

    /** Le sujet après {@code event}, de séquence {@code version}. */
    public Topic apply(TopicEvent event, long version) {
        Topic.TopicBuilder next = toBuilder().version(version);
        return switch (event) {
            case TopicEvent.TopicCreatedEvent created -> created(created, version);
            case TopicEvent.TopicEditedEvent edited -> withDetails(next, edited.details())
                    .updatedBy(edited.requestedBy()).updatedAt(edited.editedAt()).build();
            case TopicEvent.TopicStatusChangedEvent changed -> next.status(changed.status())
                    .closed(changed.closed())
                    .closedReason(changed.closed() ? changed.reason() : null)
                    .updatedBy(changed.requestedBy()).updatedAt(changed.changedAt()).build();
            case TopicEvent.TopicMemberSetEvent set -> {
                Map<String, TopicTeamRole> members = new LinkedHashMap<>(this.members);
                members.put(set.userId(), set.role());
                yield next.members(Map.copyOf(members))
                        .updatedBy(set.requestedBy()).updatedAt(set.occurredAt()).build();
            }
            case TopicEvent.TopicMemberRemovedEvent removed -> {
                Map<String, TopicTeamRole> members = new LinkedHashMap<>(this.members);
                members.remove(removed.userId());
                yield next.members(Map.copyOf(members))
                        .updatedBy(removed.requestedBy()).updatedAt(removed.occurredAt()).build();
            }
            case TopicEvent.TopicDeletedEvent _, TopicEvent.TopicUnpublishedAfterAccountDeletionEvent _ ->
                    next.build();
        };
    }

    /** Le rôle du joueur dans l'équipe, {@code null} s'il n'en est pas. */
    public @Nullable TopicTeamRole role(String userId) {
        return members.get(userId);
    }

    private static Topic.TopicBuilder withDetails(Topic.TopicBuilder builder, TopicDetails details) {
        return builder.names(details.names())
                .descriptions(details.descriptions())
                .category(details.category())
                .imageUrl(details.imageUrl())
                .bannerUrl(details.bannerUrl())
                .pictogramUrl(details.pictogramUrl())
                .titles(details.titles())
                .official(details.official());
    }

    public Topic {
        names = names == null ? Map.of() : names;
        descriptions = descriptions == null ? Map.of() : descriptions;
        titles = titles == null ? Map.of() : titles;
        members = members == null ? Map.of() : members;
    }

    /** Description dans {@code language}, sinon la française, sinon {@code null}. */
    public String descriptionIn(Language language) {
        if (language != null && descriptions.get(language) != null) {
            return descriptions.get(language);
        }
        return descriptions.get(Language.FR);
    }

    /** Langues pour lesquelles un nom est disponible. */
    public Set<Language> availableLanguages() {
        return Set.copyOf(names.keySet());
    }

    /** Nom dans la langue demandée, avec repli déterministe (FR, puis EN, puis premier). */
    public String name(Language language) {
        if (names.isEmpty()) {
            return null;
        }
        String value = names.get(language);
        if (value != null) {
            return value;
        }
        value = names.get(Language.FR);
        if (value != null) {
            return value;
        }
        value = names.get(Language.EN);
        if (value != null) {
            return value;
        }
        return names.values().iterator().next();
    }

    /** Nom de repli (FR prioritaire), utilisé par les vues historiques et le tri interne. */
    public String name() {
        return name(Language.FR);
    }
}
