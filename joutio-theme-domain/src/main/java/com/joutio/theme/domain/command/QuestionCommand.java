package com.joutio.theme.domain.command;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import com.joutio.theme.domain.model.Requester;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Map;

/**
 * Commandes d'une question, une par champ et une par transition de statut. Celles d'un {@link Requester} passent par
 * {@code QuestionCommandHandler}, qui lit son rôle dans l'équipe du sujet et le donne à l'agrégat ; les commandes du
 * système passent {@link Requester#system()}.
 */
public sealed interface QuestionCommand {

    QuestionIdentifier questionId();

    /** Ajoute une question au sujet (membre de l'équipe), un contenu par langue fournie. */
    record CreateQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            TopicIdentifier topicId,
            Map<Language, QuestionContent> contents,
            QuestionChoice correctAnswer,
            @Nullable String imageUrl,
            Instant createdAt) implements QuestionCommand {
    }

    /** Le contenu d'une langue, texte, réponses et description de l'image ; une langue nouvelle est ajoutée. */
    record UpdateQuestionContentCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            QuestionContent content,
            Instant updatedAt) implements QuestionCommand {
    }

    /** La bonne réponse, partagée entre les langues. */
    record UpdateQuestionCorrectAnswerCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            QuestionChoice correctAnswer,
            Instant updatedAt) implements QuestionCommand {
    }

    /** L'illustration ; vide, elle est effacée. */
    record UpdateQuestionImageCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            @Nullable String imageUrl,
            Instant updatedAt) implements QuestionCommand {
    }

    /** En attente ou rejetée → approuvée (gestionnaire). */
    record ApproveQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            Instant approvedAt) implements QuestionCommand {
    }

    /** → rejetée, avec son motif (gestionnaire). */
    record RejectQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            String reason,
            Instant rejectedAt) implements QuestionCommand {
    }

    /** Rejetée → de nouveau en attente (auteur ou gestionnaire). */
    record ResubmitQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            Instant resubmittedAt) implements QuestionCommand {
    }

    /**
     * Approuvée → suspendue : plus tirée dans les parties (système ou administrateur de Joutio).
     * {@code triggerReportedAt} : date du signalement déclencheur, ignoré s'il précède la dernière réactivation.
     */
    record SuspendQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            QuestionSuspensionReason reason,
            @Nullable String note,
            @Nullable Instant triggerReportedAt,
            Instant suspendedAt) implements QuestionCommand {
    }

    /** Suspendue → approuvée (gestionnaire). */
    record ReinstateQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            @Nullable String note,
            Instant reinstatedAt) implements QuestionCommand {
    }

    /** → archivée, consultable mais plus jouée (gestionnaire, ou auteur d'une question en attente ou rejetée). */
    record ArchiveQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            @Nullable String note,
            Instant archivedAt) implements QuestionCommand {
    }

    /** Archivée → en attente (gestionnaire). */
    record RestoreQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            @Nullable String note,
            Instant restoredAt) implements QuestionCommand {
    }

    /** Supprime la question (gestionnaire, auteur d'une question en attente ou rejetée, ou système). */
    record DeleteQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            Instant deletedAt) implements QuestionCommand {
    }

    /** Difficulté calculée depuis les réponses (système). */
    record UpdateQuestionDifficultyCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            QuestionDifficulty difficulty,
            Instant updatedAt) implements QuestionCommand {
    }
}
