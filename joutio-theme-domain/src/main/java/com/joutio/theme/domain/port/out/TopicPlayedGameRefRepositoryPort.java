package com.joutio.theme.domain.port.out;

import java.time.Instant;

/**
 * Port sortant - ensemble des parties connues par thème (clé naturelle {@code gameId}).
 *
 * <p>Sert de source de vérité au recalcul de {@code Topic.gamesCounter} : l'opération est
 * idempotente (une partie n'est comptée qu'une fois, même rejouée depuis le flux d'événements)
 * et donc rejouable sans dérive.</p>
 */
public interface TopicPlayedGameRefRepositoryPort {

    /** Enregistre la partie sur son thème, datée de sa création (no-op si elle est déjà connue : rejeu). */
    void record(String gameId, String topicId, Instant playedAt);

    int countByTopicId(String topicId);
}
