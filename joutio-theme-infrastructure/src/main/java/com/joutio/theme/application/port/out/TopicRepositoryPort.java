package com.joutio.theme.application.port.out;

import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.query.Topic;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.List;
import java.util.Optional;

/** Read model des sujets ({@link Topic}), tenu par {@code TopicProjection}. */
@SecondaryPort
public interface TopicRepositoryPort {

    void save(Topic topic);

    Optional<Topic> findById(TopicIdentifier topicId);

    /** Tous les sujets, tous statuts. */
    List<Topic> findAll();

    /** Les sujets dont le joueur est membre, créateur compris, du plus récemment modifié au plus ancien. */
    List<Topic> findByMember(PlayerIdentifier playerId);

    /** Les sujets dont le joueur est membre, en page de la recherche du SDK (vue {@code workshop_topic}). */
    SearchResponse<Topic> searchByMember(PlayerIdentifier memberId, SearchRequest request);

    long countByCreatorAndStatus(PlayerIdentifier creatorId, TopicStatus status);

    /** Les sujets créés par le joueur. */
    List<Topic> findByCreator(PlayerIdentifier creatorId);

    void delete(TopicIdentifier topicId);
}
