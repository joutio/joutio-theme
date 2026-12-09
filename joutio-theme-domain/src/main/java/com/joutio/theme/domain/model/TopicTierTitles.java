package com.joutio.theme.domain.model;

import org.jmolecules.ddd.types.ValueObject;

import java.util.Map;

/**
 * Les titres d'un sujet dans une langue, un par palier. Optionnels : sans titre, le client compose « palier · nom du
 * sujet ».
 */
public record TopicTierTitles(Map<TopicTitleTier, TopicTitle> values) implements ValueObject {

    public static final TopicTierTitles NONE = new TopicTierTitles(Map.of());

    public TopicTierTitles {
        values = Map.copyOf(values);
    }

    public boolean none() {
        return values.isEmpty();
    }
}
