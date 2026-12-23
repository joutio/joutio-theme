package com.joutio.theme.application.port.out;

import com.joutio.theme.domain.identifier.TopicIdentifier;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** Verrou du seed : une décision éditoriale sur un sujet arrête sa complétion automatique. */
@SecondaryPort
public interface TopicSeedPolicyPort {

    boolean isLocked(TopicIdentifier topicId);

    void lock(TopicIdentifier topicId);
}
