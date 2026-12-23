package com.joutio.theme.application.projection;

import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.game.domain.model.QuestionSnapshot;
import com.joutio.identity.domain.event.UserEvent.UserAccountDeletedEvent;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.application.port.out.ReportedGameRepositoryPort;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.model.ImageAlt;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.QuestionAnswers;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.domain.model.QuestionText;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * La mini-projection côté commande des parties de game ({@code cmd_game}, {@code cmd_game_seat},
 * {@code cmd_game_question}), lue par {@code QuestionReportFactsPort}, jamais par un {@code @QueryHandler}. Groupe
 * dédié, rejouable, avec son propre token ; seule source de ses tables. Une ligne par fait, enregistrée par son
 * identifiant : un rejeu redonne le même état.
 */
@Component
@ProcessingGroup("theme-command-report")
public class ReportedGameProjector {

    private final ReportedGameRepositoryPort games;

    public ReportedGameProjector(ReportedGameRepositoryPort games) {
        this.games = games;
    }

    /** Les joueurs humains et les sept questions, figées telles qu'elles seront jouées. */
    @EventHandler
    @Transactional
    public void on(GameEvent.GameCreatedEvent event) {
        Set<PlayerIdentifier> players = new LinkedHashSet<>();
        players.add(new PlayerIdentifier(event.player1Id().value()));
        if (event.player2Type() == PlayerType.HUMAN) {
            players.add(new PlayerIdentifier(event.player2Id().value()));
        }
        Map<QuestionIdentifier, QuestionReportSnapshot> questions = new LinkedHashMap<>();
        for (QuestionSnapshot question : event.questions().values()) {
            questions.put(new QuestionIdentifier(question.questionId().value()), snapshot(question));
        }
        games.saveGame(gameIdOf(event.gameId()), players, questions);
    }

    /** L'abandon est suivi d'un {@code GameEndedEvent} : seule la fin marque la partie terminée. */
    @EventHandler
    @Transactional
    public void on(GameEvent.GameEndedEvent event) {
        games.finish(gameIdOf(event.gameId()));
    }

    @EventHandler
    @Transactional
    public void on(GameEvent.GameCancelledEvent event) {
        games.delete(gameIdOf(event.gameId()));
    }

    @EventHandler
    @Transactional
    public void on(UserAccountDeletedEvent event) {
        games.forget(new PlayerIdentifier(event.userId().value()));
    }

    private static GameIdentifier gameIdOf(com.joutio.game.domain.identifier.GameIdentifier gameId) {
        return new GameIdentifier(gameId.value());
    }

    /** La question telle que game l'a figée, dans le vocabulaire de theme. */
    private static QuestionReportSnapshot snapshot(QuestionSnapshot question) {
        Map<Language, QuestionContent> contents = new EnumMap<>(Language.class);
        question.translations().values().forEach((language, played) -> {
            Map<QuestionChoice, String> answers = new EnumMap<>(QuestionChoice.class);
            played.answers().values().forEach((choice, text) -> answers.put(QuestionChoice.valueOf(choice.name()), text));
            contents.put(language, new QuestionContent(
                    language,
                    new QuestionText(played.text().value()),
                    new QuestionAnswers(answers),
                    imageAlt(played.imageAlt())));
        });
        MediaUrl imageUrl = null;
        if (question.imageUrl() != null) {
            imageUrl = new MediaUrl(question.imageUrl().value());
        }
        return new QuestionReportSnapshot(
                new QuestionContents(contents),
                QuestionChoice.valueOf(question.correctAnswer().name()),
                imageUrl);
    }

    private static @Nullable ImageAlt imageAlt(com.joutio.game.domain.model.@Nullable ImageAlt imageAlt) {
        if (imageAlt == null) {
            return null;
        }
        return new ImageAlt(imageAlt.value());
    }
}
