package com.joutio.theme.domain.model;

import org.jmolecules.ddd.types.ValueObject;

/**
 * Les questions jouables d'un sujet : approuvées dans sa langue la mieux fournie. Un total toutes langues publierait
 * un sujet injouable.
 */
public record PlayableQuestions(int count) implements ValueObject {

    /** Le minimum pour publier un sujet, et pour qu'il reste publié. */
    public static final int MINIMUM = 7;

    public boolean enough() {
        return count >= MINIMUM;
    }
}
