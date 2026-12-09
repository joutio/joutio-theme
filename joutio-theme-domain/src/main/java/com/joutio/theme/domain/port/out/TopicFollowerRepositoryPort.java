package com.joutio.theme.domain.port.out;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.List;

/**
 * Les abonnés d'un sujet, recopiés des suivis du joueur ({@code joutio-player}) : la source du compteur
 * {@code followers} de la popularité, recompté à chaque changement.
 */
@SecondaryPort
public interface TopicFollowerRepositoryPort {

    void add(TopicIdentifier topicId, PlayerIdentifier playerId);

    void remove(TopicIdentifier topicId, PlayerIdentifier playerId);

    /** Retire tous les suivis du joueur et rend les sujets qu'il suivait. */
    List<TopicIdentifier> removeAllOf(PlayerIdentifier playerId);

    int countByTopic(TopicIdentifier topicId);

    void deleteAll();
}
