package com.joutio.theme.application.service;

import com.joutio.theme.application.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.domain.query.TopicQuery.SearchWorkshopTopicsQuery;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.jmolecules.ddd.annotation.Service;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Prévient l'équipe d'un sujet qu'il a changé dans son atelier : l'identifiant du sujet est poussé aux abonnements
 * {@link SearchWorkshopTopicsQuery} de ses membres. L'émission part après la transaction de la projection : le lecteur
 * qui relit voit le changement.
 */
@Service
@Component
public class WorkshopChanges {

    private final TopicRepositoryPort topics;
    private final QueryUpdateEmitter emitter;

    public WorkshopChanges(TopicRepositoryPort topics, QueryUpdateEmitter emitter) {
        this.topics = topics;
        this.emitter = emitter;
    }

    /** Le sujet a changé pour ces joueurs. */
    public void notify(TopicIdentifier topicId, Set<PlayerIdentifier> members) {
        emitter.emit(SearchWorkshopTopicsQuery.class, query -> members.contains(query.viewerId()), topicId);
    }

    /** Le sujet a changé pour son équipe, lue dans le read model ; rien pour un sujet absent. */
    public void notifyTeam(TopicIdentifier topicId) {
        topics.findById(topicId).ifPresent(topic -> notify(topicId, membersOf(topic)));
    }

    public static Set<PlayerIdentifier> membersOf(Topic topic) {
        return topic.team().members().keySet();
    }
}
