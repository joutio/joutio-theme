package com.joutio.theme.domain.port.out;

import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * Journal des réponses déjà comptées pour la difficulté : la clé {@code (partie, manche, joueur)} garantit qu'une
 * réponse rejouée n'est comptée qu'une fois.
 */
@SecondaryPort
public interface QuestionAnswerRecordPort {

    /** Enregistre une réponse humaine ; {@code false} si elle était déjà comptée. */
    boolean record(GameIdentifier gameId, String round, PlayerIdentifier playerId, QuestionIdentifier questionId,
                   boolean correct);
}
