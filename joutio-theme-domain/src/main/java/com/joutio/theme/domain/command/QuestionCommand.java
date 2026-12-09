package com.joutio.theme.domain.command;

import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import com.joutio.theme.domain.model.Requester;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.jmolecules.architecture.cqrs.Command;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Commandes d'une question, une par champ et une par transition de statut. Celles d'un {@link Requester} passent par
 * {@code QuestionCommandHandler}, qui lit son rôle dans l'équipe du sujet et le donne à l'agrégat ; les commandes du
 * système passent {@link Requester#system()}.
 */
public sealed interface QuestionCommand {

    QuestionIdentifier questionId();

    /** Ajoute une question au sujet (membre de l'équipe), un contenu par langue fournie. */
    @Command
    record CreateQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            TopicIdentifier topicId,
            QuestionContents contents,
            QuestionChoice correctAnswer,
            @Nullable MediaUrl imageUrl,
            Instant createdAt) implements QuestionCommand {
    }

    /** Le contenu d'une langue, texte, réponses et description de l'image ; une langue nouvelle est ajoutée. */
    @Command
    record UpdateQuestionContentCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            QuestionContent content,
            Instant updatedAt) implements QuestionCommand {
    }

    /** La bonne réponse, partagée entre les langues. */
    @Command
    record UpdateQuestionCorrectAnswerCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            QuestionChoice correctAnswer,
            Instant updatedAt) implements QuestionCommand {
    }

    /** L'illustration ; nulle, elle est effacée. */
    @Command
    record UpdateQuestionImageCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            @Nullable MediaUrl imageUrl,
            Instant updatedAt) implements QuestionCommand {
    }

    /** En attente ou rejetée → approuvée (gestionnaire). */
    @Command
    record ApproveQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            Instant approvedAt) implements QuestionCommand {
    }

    /** → rejetée, avec son motif (gestionnaire). */
    @Command
    record RejectQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            ModerationNote reason,
            Instant rejectedAt) implements QuestionCommand {
    }

    /** Rejetée → de nouveau en attente (auteur ou gestionnaire). */
    @Command
    record ResubmitQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            Instant resubmittedAt) implements QuestionCommand {
    }

    /**
     * Approuvée → suspendue : plus tirée dans les parties (système ou administrateur de Joutio).
     * {@code triggerReportedAt} : date du signalement déclencheur, ignoré s'il précède la dernière réactivation.
     */
    @Command
    record SuspendQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            QuestionSuspensionReason reason,
            @Nullable ModerationNote note,
            @Nullable Instant triggerReportedAt,
            Instant suspendedAt) implements QuestionCommand {
    }

    /** Suspendue → approuvée (gestionnaire). */
    @Command
    record ReinstateQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            @Nullable ModerationNote note,
            Instant reinstatedAt) implements QuestionCommand {
    }

    /** → archivée, consultable mais plus jouée (gestionnaire, ou auteur d'une question en attente ou rejetée). */
    @Command
    record ArchiveQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            @Nullable ModerationNote note,
            Instant archivedAt) implements QuestionCommand {
    }

    /** Archivée → en attente (gestionnaire). */
    @Command
    record RestoreQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            @Nullable ModerationNote note,
            Instant restoredAt) implements QuestionCommand {
    }

    /** Supprime la question (gestionnaire, auteur d'une question en attente ou rejetée, ou système). */
    @Command
    record DeleteQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            Requester requester,
            Instant deletedAt) implements QuestionCommand {
    }

    /** Difficulté calculée depuis les réponses (système). */
    @Command
    record UpdateQuestionDifficultyCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            QuestionDifficulty difficulty,
            Instant updatedAt) implements QuestionCommand {
    }
}
