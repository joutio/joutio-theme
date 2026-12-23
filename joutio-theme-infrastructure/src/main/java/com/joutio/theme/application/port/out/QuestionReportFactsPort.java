package com.joutio.theme.application.port.out;

import com.joutio.microservice.core.application.port.AggregatePort;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.model.ReportedGame;
import com.joutio.theme.domain.model.ReportedQuestion;
import org.jmolecules.architecture.hexagonal.SecondaryPort;
import org.jspecify.annotations.Nullable;

/**
 * Les faits d'un signalement de question, lus dans les mini-projections côté commande : la question et son sujet
 * ({@code cmd_topic_question}, {@code cmd_creator_topic}), la partie ({@code cmd_game}, {@code cmd_game_seat},
 * {@code cmd_game_question}, groupe {@code theme-command-report}). Aucune règle ici, le domaine juge.
 */
@SecondaryPort
@AggregatePort
public interface QuestionReportFactsPort {

    /** Aucune si la question ou son sujet n'y sont pas (supprimés, pas encore projetés). */
    @Nullable ReportedQuestion questionOf(QuestionIdentifier questionId);

    /** La partie, avec la question signalée telle qu'elle y a été jouée ; aucune si la partie n'y est pas. */
    @Nullable ReportedGame gameOf(GameIdentifier gameId, QuestionIdentifier questionId);
}
