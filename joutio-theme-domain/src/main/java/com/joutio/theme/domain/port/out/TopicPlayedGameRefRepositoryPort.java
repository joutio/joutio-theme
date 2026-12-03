package com.joutio.theme.domain.port.out;

import java.time.Instant;

/**
 * Les parties connues de chaque sujet, datées de leur création (clé naturelle {@code gameId}) : la fenêtre du tri
 * « En ce moment » ({@code TRENDING}). Rejouable : une partie n'est enregistrée qu'une fois.
 */
public interface TopicPlayedGameRefRepositoryPort {

    /** Enregistre la partie sur son thème, datée de sa création (no-op si elle est déjà connue : rejeu). */
    void record(String gameId, String topicId, Instant playedAt);
}
