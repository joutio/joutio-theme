package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.TopicIdentifier;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Titres thématiques personnalisés d'un sujet, dans une langue : un libellé par palier de rareté (ex. Histoire →
 * {@code OR: "Maréchal d'Empire"}). Optionnels : sans titre, le client compose « palier · nom du sujet ».
 *
 * <p>Les clés de palier sont le miroir de {@code MasteryTier} (progression) : le domaine theme ne dépend d'aucun autre
 * {@code *-domain}. Toute clé inconnue est refusée.</p>
 */
public final class TopicTitles {

    /** Clés de palier attendues, dans l'ordre croissant. */
    public static final List<String> TIERS = List.of(
            "FER", "BRONZE", "ARGENT", "OR", "PLATINE", "EMERAUDE", "DIAMANT");

    public static final int MAX_LABEL_LENGTH = 40;

    private TopicTitles() {
    }

    /**
     * Les titres d'une langue, normalisés : paliers en majuscules, libellés sans espaces autour. Une carte vide
     * efface les titres de la langue.
     */
    public static Map<String, String> normalize(TopicIdentifier topicId, Map<String, String> titles) {
        Map<String, String> clean = new LinkedHashMap<>();
        if (titles == null) {
            return clean;
        }
        for (Map.Entry<String, String> entry : titles.entrySet()) {
            String tier = requireTier(topicId, entry.getKey());
            String label = requireLabel(topicId, tier, entry.getValue());
            clean.put(tier, label);
        }
        return clean;
    }

    private static String requireTier(TopicIdentifier topicId, String tier) {
        String key = "";
        if (tier != null) {
            key = tier.trim().toUpperCase();
        }
        if (!TIERS.contains(key)) {
            throw new TopicProblems.InvalidTopicTitlesProblem(topicId.value(), "unknown mastery tier '" + tier + "'");
        }
        return key;
    }

    private static String requireLabel(TopicIdentifier topicId, String tier, String label) {
        if (label == null || label.isBlank()) {
            throw new TopicProblems.InvalidTopicTitlesProblem(topicId.value(), "title label is required for " + tier);
        }
        String value = label.trim();
        if (value.length() > MAX_LABEL_LENGTH) {
            throw new TopicProblems.InvalidTopicTitlesProblem(topicId.value(),
                    "title label too long for " + tier + " (" + value.length() + " > " + MAX_LABEL_LENGTH + ")");
        }
        return value;
    }
}
