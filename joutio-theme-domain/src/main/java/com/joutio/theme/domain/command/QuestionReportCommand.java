package com.joutio.theme.domain.command;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportThreadIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.QuestionReportReasons;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.domain.model.ReportComment;
import com.joutio.theme.domain.model.Requester;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.jmolecules.architecture.cqrs.Command;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/** Commandes du fil des signalements d'une question ({@code QuestionReportThreadAggregate}). */
public sealed interface QuestionReportCommand {

    QuestionReportThreadIdentifier threadId();

    /**
     * Dépose un signalement sur le fil de la question. Idempotente : si le joueur a déjà un signalement ouvert sur la
     * question, aucun fait n'est émis et l'identifiant existant est rendu.
     *
     * @param topicCreatorId créateur du sujet, figé pour que notification le prévienne sans lecture
     */
    @Command
    record ReportQuestionCommand(
            @TargetAggregateIdentifier QuestionReportThreadIdentifier threadId,
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            PlayerIdentifier topicCreatorId,
            PlayerIdentifier reporterId,
            @Nullable GameIdentifier gameId,
            QuestionReportReasons reasons,
            @Nullable ReportComment comment,
            Language language,
            QuestionReportSnapshot snapshot,
            Instant reportedAt) implements QuestionReportCommand {
    }

    /**
     * Clôt un signalement, la question corrigée (gestionnaire du sujet, ou administrateur de Joutio). Sans effet sur
     * un signalement déjà clos. Traitée par {@code QuestionCommandHandler}, qui lit le rôle du demandeur.
     */
    @Command
    record ResolveQuestionReportCommand(
            @TargetAggregateIdentifier QuestionReportThreadIdentifier threadId,
            QuestionReportIdentifier reportId,
            Requester requester,
            @Nullable ModerationNote note,
            Instant resolvedAt) implements QuestionReportCommand {
    }

    /** Clôt un signalement sans modifier la question ; mêmes droits que {@link ResolveQuestionReportCommand}. */
    @Command
    record DismissQuestionReportCommand(
            @TargetAggregateIdentifier QuestionReportThreadIdentifier threadId,
            QuestionReportIdentifier reportId,
            Requester requester,
            @Nullable ModerationNote note,
            Instant dismissedAt) implements QuestionReportCommand {
    }
}
