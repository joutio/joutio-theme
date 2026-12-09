package com.joutio.theme.application.projection;

import com.joutio.game.domain.event.GameEvent;
import com.joutio.game.domain.model.PlayerType;
import com.joutio.microservice.core.domain.constant.JoutioConstants;
import com.joutio.theme.domain.command.QuestionCommand;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.model.QuestionAnswerStats;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionRules;
import com.joutio.theme.domain.port.out.QuestionAnswerRecordPort;
import com.joutio.theme.domain.port.out.QuestionAnswerStatsRepositoryPort;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Compte les réponses humaines de chaque question ({@code QuestionAnsweredEvent} de {@code joutio-game} ; une
 * non-réponse compte comme une erreur), puis demande à {@code QuestionAggregate} sa difficulté déduite au-delà de
 * {@link QuestionRules#MIN_ANSWERS_FOR_DIFFICULTY} réponses. Une réponse n'est comptée qu'une fois par partie,
 * manche et joueur ; l'agrégat n'émet rien si la difficulté ne change pas.
 */
@Component
@ProcessingGroup("theme-projection")
public class QuestionDifficultyProjection {

    private final CommandGateway commands;
    private final QuestionAnswerStatsRepositoryPort stats;
    private final QuestionAnswerRecordPort answers;

    public QuestionDifficultyProjection(CommandGateway commands,
                                        QuestionAnswerStatsRepositoryPort stats,
                                        QuestionAnswerRecordPort answers) {
        this.commands = commands;
        this.stats = stats;
        this.answers = answers;
    }

    @EventHandler
    @Transactional
    public void on(GameEvent.QuestionAnsweredEvent event) {
        if (event.playerType() != PlayerType.HUMAN) {
            return;
        }
        PlayerIdentifier playerId = new PlayerIdentifier(event.playerId().value());
        if (JoutioConstants.SYSTEM_USER_ID.equals(playerId.value())) {
            return;
        }
        QuestionIdentifier questionId = new QuestionIdentifier(event.questionId().value());
        boolean counted = answers.record(
                new GameIdentifier(event.gameId().value()),
                String.valueOf(event.round()),
                playerId,
                questionId,
                event.correct());
        if (!counted) {
            return;
        }
        QuestionAnswerStats updated = stats.findById(questionId)
                .orElseGet(() -> QuestionAnswerStats.empty(questionId))
                .withAnswer(event.correct());
        stats.save(updated);
        QuestionDifficulty difficulty = QuestionRules.difficultyFor(updated.correctCount(), updated.answerCount());
        commands.send(new QuestionCommand.UpdateQuestionDifficultyCommand(
                questionId,
                difficulty,
                event.answeredAt()));
    }
}
