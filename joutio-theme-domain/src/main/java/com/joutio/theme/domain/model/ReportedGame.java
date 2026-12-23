package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.QuestionReportProblems;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

import java.util.Set;

/**
 * La partie d'où vient un signalement de question, recopiée côté commande des faits de game
 * ({@code QuestionReportFactsPort}).
 *
 * @param finished       la partie est terminée
 * @param players        les joueurs de la partie
 * @param playedQuestion la question signalée telle qu'elle a été jouée dans la partie, aucune si elle n'y a pas été
 *                       jouée
 */
public record ReportedGame(GameIdentifier gameId,
                           boolean finished,
                           Set<PlayerIdentifier> players,
                           @Nullable QuestionReportSnapshot playedQuestion) implements ValueObject {

    public ReportedGame {
        players = Set.copyOf(players);
    }

    /**
     * Le signalant a joué la question dans cette partie, terminée ; rend la question telle qu'elle a été jouée, que le
     * signalement fige.
     */
    public QuestionReportSnapshot requirePlayedBy(PlayerIdentifier reporterId, ReportedQuestion question) {
        if (!finished) {
            throw notAllowed(question, gameId, "The game is not finished");
        }
        if (!players.contains(reporterId)) {
            throw notAllowed(question, gameId, "The reporter did not play this game");
        }
        if (playedQuestion == null) {
            throw notAllowed(question, gameId, "The question was not played in this game");
        }
        return playedQuestion;
    }

    /** La partie n'est pas (encore) connue côté commande. */
    public static QuestionReportProblems.QuestionReportNotAllowedProblem unknown(ReportedQuestion question,
                                                                                 GameIdentifier gameId) {
        return notAllowed(question, gameId, "The game is unknown");
    }

    private static QuestionReportProblems.QuestionReportNotAllowedProblem notAllowed(ReportedQuestion question,
                                                                                     GameIdentifier gameId,
                                                                                     String detail) {
        return new QuestionReportProblems.QuestionReportNotAllowedProblem(
                question.questionId().value(), gameId.value(), detail);
    }
}
