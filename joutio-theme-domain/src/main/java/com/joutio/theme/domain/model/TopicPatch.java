package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Modification d'un sujet ({@code EditTopicCommand}) : un champ {@code null} reste inchangé.
 *
 * <ul>
 *   <li>{@code names}, {@code descriptions} : les langues données sont remplacées ; une description vide l'efface ;</li>
 *   <li>{@code imageUrl}, {@code bannerUrl}, {@code pictogramUrl} : une chaîne vide efface ;</li>
 *   <li>{@code titles} : remplace tous les titres, une carte vide les efface.</li>
 * </ul>
 */
public record TopicPatch(
        @Nullable Map<Language, String> names,
        @Nullable Map<Language, String> descriptions,
        @Nullable TopicCategory category,
        @Nullable String imageUrl,
        @Nullable String bannerUrl,
        @Nullable String pictogramUrl,
        @Nullable Map<Language, Map<String, String>> titles) {

    /** Les détails après modification. */
    public TopicDetails applyTo(TopicDetails details) {
        Map<Language, String> nextNames = new HashMap<>(details.names());
        if (names != null) {
            nextNames.putAll(names);
        }
        Map<Language, String> nextDescriptions = new HashMap<>(details.descriptions());
        if (descriptions != null) {
            descriptions.forEach((language, text) -> {
                if (text == null || text.isBlank()) {
                    nextDescriptions.remove(language);
                } else {
                    nextDescriptions.put(language, text);
                }
            });
        }
        return new TopicDetails(
                nextNames,
                nextDescriptions,
                category == null ? details.category() : category,
                url(imageUrl, details.imageUrl()),
                url(bannerUrl, details.bannerUrl()),
                url(pictogramUrl, details.pictogramUrl()),
                titles == null ? details.titles() : titles,
                details.official());
    }

    private static @Nullable String url(@Nullable String patch, @Nullable String current) {
        if (patch == null) {
            return current;
        }
        return patch.isBlank() ? null : patch;
    }
}
