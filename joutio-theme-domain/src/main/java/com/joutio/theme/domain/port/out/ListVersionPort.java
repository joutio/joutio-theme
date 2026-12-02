package com.joutio.theme.domain.port.out;

/**
 * Port sortant - version d'une liste en ressource ({@code topics-by-member}, {@code topic-queue},
 * {@code question-reports}) : un compteur par liste et par propriétaire, incrémenté atomiquement à chaque changement,
 * donc monotone même si plusieurs segments écrivent en même temps.
 */
public interface ListVersionPort {

    /** Incrémente la version et renvoie la nouvelle valeur (1 à la première écriture). */
    long increment(String list, String ownerId);

    /** Version courante, 0 si la liste n'a encore jamais changé. */
    long current(String list, String ownerId);
}
