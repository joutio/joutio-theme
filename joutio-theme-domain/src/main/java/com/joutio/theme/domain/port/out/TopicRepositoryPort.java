package com.joutio.theme.domain.port.out;

import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.query.Topic;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** Read model des sujets ({@link Topic}), tenu par {@code TopicProjection}. */
@SecondaryPort
public interface TopicRepositoryPort {

    void save(Topic topic);

    Optional<Topic> findById(TopicIdentifier topicId);

    List<Topic> findAllById(Collection<TopicIdentifier> topicIds);

    /** Tous les sujets, tous statuts. */
    List<Topic> findAll();

    /** Les sujets dont le joueur est membre, créateur compris, du plus récemment modifié au plus ancien. */
    List<Topic> findByMember(PlayerIdentifier playerId);

    /** Les sujets créés par le joueur. */
    List<Topic> findByCreator(PlayerIdentifier creatorId);

    /** Filtres {@code creatorId}, {@code status}, {@code category} ; tri par défaut {@code updatedAt} décroissant. */
    SearchResponse<Topic> search(SearchRequest request);

    void delete(TopicIdentifier topicId);
}
