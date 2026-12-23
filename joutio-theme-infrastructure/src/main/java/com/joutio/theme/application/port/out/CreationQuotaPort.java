package com.joutio.theme.application.port.out;

import com.joutio.microservice.core.application.port.AggregatePort;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicQuota;
import com.joutio.theme.domain.model.TopicStatus;
import org.jmolecules.architecture.hexagonal.SecondaryPort;
import org.jspecify.annotations.Nullable;

/**
 * Les faits des plafonds de création ({@link TopicQuota}), lus dans la mini-projection côté commande ({@code cmd_*},
 * groupes {@code theme-command-quota} et {@code theme-command-rights}) : plan du créateur, ses sujets publiés, les questions comptées d'un sujet.
 * Aucune règle ici, le domaine juge. Un comptage peut avoir le léger retard de la projection.
 */
@SecondaryPort
@AggregatePort
public interface CreationQuotaPort {

    /** Le quota vu par le sujet lui-même : créateur et statut viennent de son état, le reste est lu. */
    TopicQuota quotaOf(TopicIdentifier topicId, PlayerIdentifier creatorId, TopicStatus status);

    /** Le quota du sujet d'une question, lu en entier ; aucun si le sujet n'y est pas (supprimé, pas encore projeté). */
    @Nullable TopicQuota quotaOf(TopicIdentifier topicId);
}
