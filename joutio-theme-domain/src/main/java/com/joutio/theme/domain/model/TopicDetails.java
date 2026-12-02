package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * Ce qui s'édite d'un sujet, dans son état complet : porté par {@code TopicCreatedEvent} et {@code TopicEditedEvent}.
 *
 * @param descriptions description par langue
 * @param titles       titres personnalisés par langue puis palier, vide sans titre
 * @param official     badge « Officiel », posé par un administrateur
 */
public record TopicDetails(
        Map<Language, String> names,
        Map<Language, String> descriptions,
        TopicCategory category,
        @Nullable String imageUrl,
        @Nullable String bannerUrl,
        @Nullable String pictogramUrl,
        Map<Language, Map<String, String>> titles,
        boolean official
) {

    public TopicDetails {
        names = names == null ? Map.of() : Map.copyOf(names);
        descriptions = descriptions == null ? Map.of() : Map.copyOf(descriptions);
        titles = titles == null ? Map.of() : Map.copyOf(titles);
    }

    public TopicDetails withOfficial(boolean official) {
        return new TopicDetails(names, descriptions, category, imageUrl, bannerUrl, pictogramUrl, titles, official);
    }
}
