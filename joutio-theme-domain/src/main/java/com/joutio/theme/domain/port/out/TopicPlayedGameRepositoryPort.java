package com.joutio.theme.domain.port.out;

import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;

import java.time.Instant;
import java.util.Map;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * Les parties créées sur chaque sujet, datées de leur création : la fenêtre des sujets « En ce moment ». Rejouable :
 * une partie n'est enregistrée qu'une fois.
 */
@SecondaryPort
public interface TopicPlayedGameRepositoryPort {

    /** Enregistre la partie ; {@code false} si elle était déjà connue (rejeu). */
    boolean record(GameIdentifier gameId, TopicIdentifier topicId, Instant playedAt);

    /** Parties créées depuis {@code since}, par sujet. */
    Map<TopicIdentifier, Long> countPlayedSince(Instant since);

    int countByTopic(TopicIdentifier topicId);

    /** Efface toutes les parties (remise à zéro de la projection). */
    void deleteAll();
}
