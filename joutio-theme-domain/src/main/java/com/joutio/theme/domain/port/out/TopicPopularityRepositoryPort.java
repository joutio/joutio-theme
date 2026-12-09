package com.joutio.theme.domain.port.out;

import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.query.TopicPopularity;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** Read model de la popularité des sujets ({@code topic_popularity}), versionné par ligne. */
@SecondaryPort
public interface TopicPopularityRepositoryPort {

    /** Écrit la popularité et la renvoie à sa nouvelle version. */
    TopicPopularity save(TopicPopularity popularity);

    Optional<TopicPopularity> find(TopicIdentifier topicId);

    /** La popularité de chaque sujet demandé qui en a une. */
    Map<TopicIdentifier, TopicPopularity> findAll(Collection<TopicIdentifier> topicIds);

    void delete(TopicIdentifier topicId);

    /** Efface toutes les popularités (remise à zéro de la projection). */
    void deleteAll();
}
