package com.joutio.theme.domain.model;

import org.jmolecules.ddd.types.ValueObject;

import java.text.Normalizer;

/**
 * Un texte tel que la recherche le compare : minuscules, sans accents ni diacritiques, sans espaces autour. Il
 * alimente les colonnes de recherche des sujets et des questions, et normalise le texte cherché.
 */
public record SearchText(String value) implements ValueObject {

    public static SearchText of(String text) {
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        String normalized = decomposed.replaceAll("\\p{M}+", "").toLowerCase().trim();
        return new SearchText(normalized);
    }
}
