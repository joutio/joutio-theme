package com.joutio.theme.domain.model;

import java.text.Normalizer;

/**
 * Normalisation de texte pour la recherche : minuscules, sans accents ni diacritiques.
 * Elle alimente les colonnes de recherche des sujets et des questions, et normalise le texte cherché.
 */
public final class SearchText {

    private SearchText() {
    }

    public static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "").toLowerCase().trim();
    }
}
