package com.joutio.theme.application.port.out;

import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.Map;
import java.util.Set;

/** L'écriture des tables {@code cmd_*} des parties de game : sièges et questions figées. */
@SecondaryPort
public interface ReportedGameRepositoryPort {

    void saveGame(GameIdentifier gameId,
                  Set<PlayerIdentifier> players,
                  Map<QuestionIdentifier, QuestionReportSnapshot> questions);

    /** Sans effet si la partie n'y est pas. */
    void finish(GameIdentifier gameId);

    /** Une partie annulée ne se signale pas. */
    void delete(GameIdentifier gameId);

    /** Compte supprimé : ses sièges. */
    void forget(PlayerIdentifier playerId);
}
