package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.application.port.out.ReportedGameRepositoryPort;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandGameJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandGameQuestionJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandGameQuestionKey;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandGameSeatJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandGameSeatKey;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandGameJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandGameQuestionJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandGameSeatJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Set;

/** L'écriture des tables {@code cmd_*} des parties de game, chaque ligne par son identifiant. */
@Component
@SecondaryAdapter
public class ReportedGameRepositoryAdapter implements ReportedGameRepositoryPort {

    private final CommandGameJpaRepository games;
    private final CommandGameSeatJpaRepository seats;
    private final CommandGameQuestionJpaRepository questions;

    public ReportedGameRepositoryAdapter(CommandGameJpaRepository games,
                                         CommandGameSeatJpaRepository seats,
                                         CommandGameQuestionJpaRepository questions) {
        this.games = games;
        this.seats = seats;
        this.questions = questions;
    }

    @Override
    @Transactional
    public void saveGame(GameIdentifier gameId,
                         Set<PlayerIdentifier> players,
                         Map<QuestionIdentifier, QuestionReportSnapshot> played) {
        CommandGameJpaEntity game = new CommandGameJpaEntity();
        game.setGameId(gameId.value());
        game.setFinished(false);
        games.save(game);
        for (PlayerIdentifier player : players) {
            CommandGameSeatJpaEntity seat = new CommandGameSeatJpaEntity();
            seat.setId(new CommandGameSeatKey(gameId.value(), player.value()));
            seats.save(seat);
        }
        played.forEach((questionId, snapshot) -> {
            CommandGameQuestionJpaEntity question = new CommandGameQuestionJpaEntity();
            question.setId(new CommandGameQuestionKey(gameId.value(), questionId.value()));
            question.setSnapshot(QuestionContentMapping.toJson(snapshot));
            questions.save(question);
        });
    }

    @Override
    @Transactional
    public void finish(GameIdentifier gameId) {
        games.findById(gameId.value()).ifPresent(game -> game.setFinished(true));
    }

    @Override
    @Transactional
    public void delete(GameIdentifier gameId) {
        questions.deleteByIdGameId(gameId.value());
        seats.deleteByIdGameId(gameId.value());
        games.deleteById(gameId.value());
    }

    @Override
    @Transactional
    public void forget(PlayerIdentifier playerId) {
        seats.deleteByIdPlayerId(playerId.value());
    }
}
