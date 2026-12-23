package com.joutio.theme.domain.command;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportThreadIdentifier;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.QuestionReportOutcome;
import com.joutio.theme.domain.model.QuestionReportReasons;
import com.joutio.theme.domain.model.ReportComment;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.jmolecules.architecture.cqrs.Command;
import org.jspecify.annotations.Nullable;

/** Commandes du fil des signalements d'une question ({@code QuestionReportThreadAggregate}). */
public sealed interface QuestionReportCommand {

    QuestionReportThreadIdentifier threadId();

    /**
     * Dépose un signalement sur le fil de la question. Idempotente : si le joueur a déjà un signalement ouvert sur la
     * question, aucun fait n'est émis et l'identifiant existant est rendu. La commande ne porte que l'intention du
     * joueur : la question, son sujet et la partie sont lus côté commande par le fil, qui juge que le signalant a joué
     * la question dans cette partie terminée.
     */
    @Command
    record ReportQuestionCommand(
            @TargetAggregateIdentifier QuestionReportThreadIdentifier threadId,
            QuestionIdentifier questionId,
            PlayerIdentifier reporterId,
            GameIdentifier gameId,
            QuestionReportReasons reasons,
            @Nullable ReportComment comment,
            Language language) implements QuestionReportCommand {
    }

    /**
     * Clôt un signalement, la question corrigée (gestionnaire du sujet, ou administrateur de Joutio). Sans effet sur
     * un signalement déjà clos. Le rôle du demandeur est lu par {@code TopicTeamPort}.
     */
    @Command
    record ResolveQuestionReportCommand(
            @TargetAggregateIdentifier QuestionReportThreadIdentifier threadId,
            QuestionReportIdentifier reportId,
            PlayerIdentifier requesterId,
            @Nullable ModerationNote note) implements QuestionReportCommand {
    }


    /**
     * Clôt tous les signalements ouverts de la question avec la même issue (gestionnaire du sujet, ou administrateur
     * de Joutio) : un fait par signalement ouvert, aucun s'il n'y en a pas.
     */
    @Command
    record CloseOpenQuestionReportsCommand(
            @TargetAggregateIdentifier QuestionReportThreadIdentifier threadId,
            PlayerIdentifier requesterId,
            QuestionReportOutcome outcome,
            @Nullable ModerationNote note) implements QuestionReportCommand {
    }
}
