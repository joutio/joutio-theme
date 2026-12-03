package com.joutio.theme.domain.command;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.model.QuestionReportReason;
import com.joutio.theme.domain.model.QuestionReportResolution;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.domain.model.Requester;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;
import java.util.Set;

public interface QuestionReportCommand {

    String threadId();

    /**
     * Dépose un signalement sur le fil de la question ({@link
     * com.joutio.theme.domain.model.QuestionReportRules#threadId}). Le handler est idempotent : si le joueur a déjà un
     * signalement ouvert sur la question, aucun événement n'est émis et l'identifiant existant est retourné.
     */
    record ReportQuestionCommand(
            @TargetAggregateIdentifier String threadId,
            String questionId,
            String topicId,
            String topicCreatorId,
            String reporterId,
            String gameId,
            Set<QuestionReportReason> reasons,
            String comment,
            Language language,
            QuestionReportSnapshot snapshot,
            Instant reportedAt
    ) implements QuestionReportCommand {
    }

    /**
     * Clôture un signalement (résolu ou ignoré) : gestionnaire du sujet, ou administrateur de Joutio. Idempotent sur un
     * signalement déjà clos.
     */
    record ResolveQuestionReportCommand(
            @TargetAggregateIdentifier String threadId,
            String reportId,
            QuestionReportResolution resolution,
            Requester requester,
            String note,
            Instant reviewedAt
    ) implements QuestionReportCommand {
    }
}
