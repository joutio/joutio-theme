package com.joutio.theme.application.port.out;

import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.query.TopicModeration;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.Optional;

/** Read model de la modération des sujets ({@code topic_moderation}), versionné par ligne. */
@SecondaryPort
public interface TopicModerationRepositoryPort {

    /** Écrit la modération et la renvoie à sa nouvelle version. */
    TopicModeration save(TopicModeration moderation);

    Optional<TopicModeration> find(TopicIdentifier topicId);

    void delete(TopicIdentifier topicId);
}
