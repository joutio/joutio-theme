package com.joutio.theme.domain.command;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.jmolecules.architecture.cqrs.Command;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Commandes d'une question, une par champ et une par transition de statut. Chacune porte l'identifiant du demandeur :
 * ses droits ({@link com.joutio.theme.domain.model.RequesterRights}) et son rôle dans l'équipe du sujet sont lus côté
 * commande par l'agrégat ; les commandes du système passent le compte système.
 */
public sealed interface QuestionCommand {

    QuestionIdentifier questionId();

    /** Ajoute une question au sujet (membre de l'équipe), un contenu par langue fournie. */
    @Command
    record CreateQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            PlayerIdentifier requesterId,
            TopicIdentifier topicId,
            QuestionContents contents,
            QuestionChoice correctAnswer,
            @Nullable MediaUrl imageUrl) implements QuestionCommand {
    }

    /** Le contenu d'une langue, texte, réponses et description de l'image ; une langue nouvelle est ajoutée. */
    @Command
    record UpdateQuestionContentCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            PlayerIdentifier requesterId,
            QuestionContent content) implements QuestionCommand {
    }

    /** La bonne réponse, partagée entre les langues. */
    @Command
    record UpdateQuestionCorrectAnswerCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            PlayerIdentifier requesterId,
            QuestionChoice correctAnswer) implements QuestionCommand {
    }

    /** L'illustration ; nulle, elle est effacée. */
    @Command
    record UpdateQuestionImageCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            PlayerIdentifier requesterId,
            @Nullable MediaUrl imageUrl) implements QuestionCommand {
    }

    /** En attente ou rejetée → approuvée (gestionnaire). */
    @Command
    record ApproveQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            PlayerIdentifier requesterId) implements QuestionCommand {
    }

    /** → rejetée, avec son motif (gestionnaire). */
    @Command
    record RejectQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            PlayerIdentifier requesterId,
            ModerationNote reason) implements QuestionCommand {
    }

    /** Rejetée → de nouveau en attente (auteur ou gestionnaire). */
    @Command
    record ResubmitQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            PlayerIdentifier requesterId) implements QuestionCommand {
    }

    /**
     * Approuvée → suspendue : plus tirée dans les parties (système ou administrateur de Joutio).
     * {@code triggerReportedAt} : date du signalement déclencheur, ignoré s'il précède la dernière réactivation.
     */
    @Command
    record SuspendQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            PlayerIdentifier requesterId,
            QuestionSuspensionReason reason,
            @Nullable ModerationNote note,
            @Nullable Instant triggerReportedAt) implements QuestionCommand {
    }

    /** Suspendue → approuvée (gestionnaire). */
    @Command
    record ReinstateQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            PlayerIdentifier requesterId,
            @Nullable ModerationNote note) implements QuestionCommand {
    }

    /** → archivée, consultable mais plus jouée (gestionnaire, ou auteur d'une question en attente ou rejetée). */
    @Command
    record ArchiveQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            PlayerIdentifier requesterId,
            @Nullable ModerationNote note) implements QuestionCommand {
    }

    /** Archivée → en attente (gestionnaire). */
    @Command
    record RestoreQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            PlayerIdentifier requesterId,
            @Nullable ModerationNote note) implements QuestionCommand {
    }

    /** Supprime la question (gestionnaire, auteur d'une question en attente ou rejetée, ou système). */
    @Command
    record DeleteQuestionCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            PlayerIdentifier requesterId) implements QuestionCommand {
    }

    /** Difficulté calculée depuis les réponses (système). */
    @Command
    record UpdateQuestionDifficultyCommand(
            @TargetAggregateIdentifier QuestionIdentifier questionId,
            QuestionDifficulty difficulty) implements QuestionCommand {
    }
}
