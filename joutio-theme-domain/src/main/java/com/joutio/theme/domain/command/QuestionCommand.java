package com.joutio.theme.domain.command;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionPatch;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import com.joutio.theme.domain.model.Requester;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Map;

/**
 * Commandes d'une question. Les droits sont vérifiés par {@code QuestionAggregate} depuis le {@link Requester} et son
 * rôle dans l'équipe du sujet ; les commandes du système passent {@link Requester#system()}.
 */
public interface QuestionCommand {
    String questionId();

    /** Ajoute une question au sujet (membre de l'équipe), un contenu par langue fournie. */
    record CreateQuestionCommand(
            @TargetAggregateIdentifier String questionId,
            Requester requester,
            String topicId,
            Map<Language, QuestionContent> contents,
            QuestionChoice correctAnswer,
            @Nullable String imageUrl)
            implements QuestionCommand {}

    /** Modifie contenus, bonne réponse ou illustration (gestionnaire, ou auteur d'une question en attente ou rejetée). */
    record EditQuestionCommand(@TargetAggregateIdentifier String questionId, Requester requester, QuestionPatch patch)
            implements QuestionCommand {}

    /** En attente ou rejetée → approuvée (gestionnaire). */
    record ApproveQuestionCommand(@TargetAggregateIdentifier String questionId, Requester requester)
            implements QuestionCommand {}

    /** → rejetée, avec son motif (gestionnaire). */
    record RejectQuestionCommand(@TargetAggregateIdentifier String questionId, Requester requester, String reason)
            implements QuestionCommand {}

    /** Rejetée → de nouveau en attente (auteur). */
    record ResubmitQuestionCommand(@TargetAggregateIdentifier String questionId, Requester requester)
            implements QuestionCommand {}

    /**
     * Approuvée → suspendue : plus tirée dans les parties (système ou administrateur). {@code triggerReportedAt} :
     * date du signalement déclencheur, ignoré s'il précède la dernière réactivation (rejeu).
     */
    record SuspendQuestionCommand(
            @TargetAggregateIdentifier String questionId,
            Requester requester,
            QuestionSuspensionReason reason,
            @Nullable String note,
            @Nullable Instant triggerReportedAt)
            implements QuestionCommand {}

    /** Suspendue → approuvée (gestionnaire). */
    record ReinstateQuestionCommand(@TargetAggregateIdentifier String questionId, Requester requester,
                                    @Nullable String note)
            implements QuestionCommand {}

    /** → archivée, consultable mais plus jouée (gestionnaire, ou auteur d'une question en attente ou rejetée). */
    record ArchiveQuestionCommand(@TargetAggregateIdentifier String questionId, Requester requester,
                                  @Nullable String note)
            implements QuestionCommand {}

    /** Archivée → en attente (gestionnaire). */
    record RestoreQuestionCommand(@TargetAggregateIdentifier String questionId, Requester requester,
                                  @Nullable String note)
            implements QuestionCommand {}

    /** Supprime la question (gestionnaire, auteur d'une question en attente ou rejetée, ou système). */
    record DeleteQuestionCommand(@TargetAggregateIdentifier String questionId, Requester requester)
            implements QuestionCommand {}

    /** Difficulté calculée depuis les réponses (système). */
    record UpdateQuestionDifficultyCommand(@TargetAggregateIdentifier String questionId, QuestionDifficulty difficulty)
            implements QuestionCommand {}
}
