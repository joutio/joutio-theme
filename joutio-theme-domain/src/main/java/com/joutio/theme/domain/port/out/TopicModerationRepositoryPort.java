package com.joutio.theme.domain.port.out;

import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.query.TopicModeration;

import java.util.Optional;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** Read model de la modération des sujets ({@code topic_moderation}), versionné par ligne. */
@SecondaryPort
public interface TopicModerationRepositoryPort {

    /** Écrit la modération et la renvoie à sa nouvelle version. */
    TopicModeration save(TopicModeration moderation);

    Optional<TopicModeration> find(TopicIdentifier topicId);

    void delete(TopicIdentifier topicId);

    /** Efface toutes les modérations (remise à zéro de la projection). */
    void deleteAll();
}
