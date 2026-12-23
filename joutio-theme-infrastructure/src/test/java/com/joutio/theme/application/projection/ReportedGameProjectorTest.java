package com.joutio.theme.application.projection;

import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.model.CancelReason;
import com.joutio.game.domain.model.Choice;
import com.joutio.game.domain.model.GameQuestions;
import com.joutio.game.domain.model.PlayerName;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.QuestionAnswers;
import com.joutio.game.domain.model.QuestionContent;
import com.joutio.game.domain.model.QuestionContents;
import com.joutio.game.domain.model.QuestionSnapshot;
import com.joutio.game.domain.model.QuestionText;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.application.port.out.ReportedGameRepositoryPort;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportedGameProjectorTest {

    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");
    private static final com.joutio.game.domain.identifier.GameIdentifier GAME =
            new com.joutio.game.domain.identifier.GameIdentifier("game-1");
    private static final GameIdentifier THEME_GAME = new GameIdentifier("game-1");

    private final InMemoryGames games = new InMemoryGames();
    private final ReportedGameProjector projector = new ReportedGameProjector(games);

    @Test
    void aCreatedGame_keepsItsHumanPlayersAndItsQuestionsAsFrozen() {
        projector.on(created(PlayerType.BOT));

        assertEquals(Set.of(new PlayerIdentifier("p1")), games.players.get(THEME_GAME));
        assertEquals(7, games.questions.get(THEME_GAME).size());
        QuestionReportSnapshot first = games.questions.get(THEME_GAME).get(new QuestionIdentifier("q0"));
        assertEquals(QuestionChoice.B, first.correctAnswer());
        assertFalse(games.finished.contains(THEME_GAME));
    }

    @Test
    void anEndedGame_isFinished_andAReplayGivesTheSameState() {
        Runnable history = () -> {
            projector.on(created(PlayerType.HUMAN));
            projector.on(ended());
        };
        history.run();
        history.run();

        assertEquals(Set.of(new PlayerIdentifier("p1"), new PlayerIdentifier("p2")), games.players.get(THEME_GAME));
        assertTrue(games.finished.contains(THEME_GAME));
    }

    @Test
    void aCancelledGame_isDropped() {
        projector.on(created(PlayerType.HUMAN));
        projector.on(new GameEvent.GameCancelledEvent(GAME, CancelReason.values()[0], NOW));

        assertTrue(games.players.isEmpty());
    }

    private static GameEvent.GameCreatedEvent created(PlayerType opponent) {
        List<QuestionSnapshot> questions = new ArrayList<>();
        for (int round = 0; round < 7; round++) {
            Map<Choice, String> answers = new EnumMap<>(Choice.class);
            for (Choice choice : Choice.values()) {
                answers.put(choice, choice.name());
            }
            QuestionContent content = new QuestionContent(new QuestionText("Q" + round + " ?"),
                    new QuestionAnswers(answers), null);
            questions.add(new QuestionSnapshot(new com.joutio.game.domain.identifier.QuestionIdentifier("q" + round),
                    new QuestionContents(Map.of(Language.FR, content)), null, null, Choice.B));
        }
        return new GameEvent.GameCreatedEvent(GAME, new com.joutio.game.domain.identifier.TopicIdentifier("t1"),
                new com.joutio.game.domain.identifier.PlayerIdentifier("p1"), new PlayerName("Un"),
                new com.joutio.game.domain.identifier.PlayerIdentifier("p2"), new PlayerName("Deux"), opponent,
                new GameQuestions(questions), null, null, null, NOW);
    }

    private static GameEvent.GameEndedEvent ended() {
        return new GameEvent.GameEndedEvent(GAME, null,
                new com.joutio.game.domain.identifier.PlayerIdentifier("p1"), new PlayerName("Un"),
                new com.joutio.game.domain.identifier.PlayerIdentifier("p2"), new PlayerName("Deux"),
                new com.joutio.game.domain.identifier.TopicIdentifier("t1"), 0, 0, 0, 0, 0, 0, 0, 0, NOW);
    }

    /** Les tables {@code cmd_*} en mémoire, chaque ligne par son identifiant. */
    private static final class InMemoryGames implements ReportedGameRepositoryPort {

        private final Map<GameIdentifier, Set<PlayerIdentifier>> players = new HashMap<>();
        private final Map<GameIdentifier, Map<QuestionIdentifier, QuestionReportSnapshot>> questions = new HashMap<>();
        private final Set<GameIdentifier> finished = new HashSet<>();

        @Override
        public void saveGame(GameIdentifier gameId,
                             Set<PlayerIdentifier> seated,
                             Map<QuestionIdentifier, QuestionReportSnapshot> played) {
            players.put(gameId, Set.copyOf(seated));
            questions.put(gameId, Map.copyOf(played));
        }

        @Override
        public void finish(GameIdentifier gameId) {
            if (players.containsKey(gameId)) {
                finished.add(gameId);
            }
        }

        @Override
        public void delete(GameIdentifier gameId) {
            players.remove(gameId);
            questions.remove(gameId);
            finished.remove(gameId);
        }

        @Override
        public void forget(PlayerIdentifier playerId) {
            players.replaceAll((gameId, seated) -> {
                Set<PlayerIdentifier> remaining = new HashSet<>(seated);
                remaining.remove(playerId);
                return Set.copyOf(remaining);
            });
        }
    }
}
