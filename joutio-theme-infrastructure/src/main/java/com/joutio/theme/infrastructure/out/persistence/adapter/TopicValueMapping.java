package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.microservice.core.domain.model.search.TextQuery;
import com.joutio.theme.domain.model.TopicDescription;
import com.joutio.theme.domain.model.TopicDescriptions;
import com.joutio.theme.domain.model.TopicName;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicTierTitles;
import com.joutio.theme.domain.model.TopicTitle;
import com.joutio.theme.domain.model.TopicTitleTier;
import com.joutio.theme.domain.model.TopicTitles;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Les valeurs d'un sujet entre le domaine et leurs colonnes {@code jsonb}, rangées par code de langue. */
final class TopicValueMapping {

    private TopicValueMapping() {
    }

    static Map<String, String> toColumn(TopicNames names) {
        Map<String, String> stored = new LinkedHashMap<>();
        for (Map.Entry<Language, TopicName> name : names.values().entrySet()) {
            stored.put(name.getKey().code(), name.getValue().value());
        }
        return stored;
    }

    static TopicNames toNames(Map<String, String> stored) {
        Map<Language, TopicName> names = new EnumMap<>(Language.class);
        for (Map.Entry<String, String> name : stored.entrySet()) {
            names.put(Language.fromCode(name.getKey()), new TopicName(name.getValue()));
        }
        return new TopicNames(names);
    }

    static Map<String, String> toColumn(TopicDescriptions descriptions) {
        Map<String, String> stored = new LinkedHashMap<>();
        for (Map.Entry<Language, TopicDescription> description : descriptions.values().entrySet()) {
            stored.put(description.getKey().code(), description.getValue().value());
        }
        return stored;
    }

    static TopicDescriptions toDescriptions(Map<String, String> stored) {
        Map<Language, TopicDescription> descriptions = new EnumMap<>(Language.class);
        for (Map.Entry<String, String> description : stored.entrySet()) {
            descriptions.put(Language.fromCode(description.getKey()), new TopicDescription(description.getValue()));
        }
        return new TopicDescriptions(descriptions);
    }

    static Map<String, Map<String, String>> toColumn(TopicTitles titles) {
        Map<String, Map<String, String>> stored = new LinkedHashMap<>();
        for (Map.Entry<Language, TopicTierTitles> language : titles.values().entrySet()) {
            Map<String, String> labels = new LinkedHashMap<>();
            for (Map.Entry<TopicTitleTier, TopicTitle> title : language.getValue().values().entrySet()) {
                labels.put(title.getKey().name(), title.getValue().value());
            }
            stored.put(language.getKey().code(), labels);
        }
        return stored;
    }

    static TopicTitles toTitles(Map<String, Map<String, String>> stored) {
        Map<Language, TopicTierTitles> titles = new EnumMap<>(Language.class);
        for (Map.Entry<String, Map<String, String>> language : stored.entrySet()) {
            Map<TopicTitleTier, TopicTitle> labels = new EnumMap<>(TopicTitleTier.class);
            for (Map.Entry<String, String> title : language.getValue().entrySet()) {
                labels.put(TopicTitleTier.valueOf(title.getKey()), new TopicTitle(title.getValue()));
            }
            titles.put(Language.fromCode(language.getKey()), new TopicTierTitles(labels));
        }
        return new TopicTitles(titles);
    }

    /** Les noms normalisés, séparés par une espace : recherche insensible aux accents et à la casse. */
    static String searchText(TopicNames names) {
        List<String> normalized = new ArrayList<>();
        for (TopicName name : names.values().values()) {
            normalized.add(TextQuery.normalize(name.value()));
        }
        return String.join(" ", normalized);
    }
}
