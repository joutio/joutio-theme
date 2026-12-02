package com.joutio.theme.application.service;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.theme.domain.model.FollowedTopicsEventResponse;
import com.joutio.theme.domain.model.FollowedTopicsResponse;
import com.joutio.theme.domain.port.out.ListVersionPort;
import com.joutio.theme.domain.port.out.TopicFollowerRefRepositoryPort;
import com.joutio.theme.domain.query.TopicQuery.GetFollowedTopicsQuery;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Les sujets suivis d'un joueur en ressource ({@link GetFollowedTopicsQuery}) : lecture, et émission de chaque entrée
 * ou sortie. {@link #added} et {@link #removed} s'appellent dans la projection, après l'écriture ; l'émission part au
 * commit. Version : compteur de la liste {@code followed-topics} du joueur.
 */
@Service
public class FollowedTopicsService {

    static final String FOLLOWED_TOPICS = "followed-topics";
    /** Sujets suivis lus au plus. */
    static final int MAX_TOPICS = 1_000;

    private final TopicFollowerRefRepositoryPort follows;
    private final ListVersionPort versions;
    private final QueryUpdateEmitter emitter;

    public FollowedTopicsService(TopicFollowerRefRepositoryPort follows, ListVersionPort versions,
                                 QueryUpdateEmitter emitter) {
        this.follows = follows;
        this.versions = versions;
        this.emitter = emitter;
    }

    public FollowedTopicsResponse read(String userId) {
        return new FollowedTopicsResponse(userId, follows.topicIdsFollowedBy(userId, MAX_TOPICS),
                versions.current(FOLLOWED_TOPICS, userId));
    }

    public void added(String userId, String topicId, Instant at) {
        emit(userId, at, new FollowedTopicsEventResponse.Added(topicId));
    }

    public void removed(String userId, String topicId, Instant at) {
        emit(userId, at, new FollowedTopicsEventResponse.Removed(topicId));
    }

    private void emit(String userId, Instant at, FollowedTopicsEventResponse event) {
        long version = versions.increment(FOLLOWED_TOPICS, userId);
        emitter.emit(GetFollowedTopicsQuery.class, query -> query.userId().equals(userId),
                EventEnvelope.of(userId, version, at, event));
    }
}
