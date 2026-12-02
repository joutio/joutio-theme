package com.joutio.theme.domain.aggregate;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.command.QuestionCommand;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionPatch;
import com.joutio.theme.domain.model.QuestionReportRules;
import com.joutio.theme.domain.model.QuestionRules;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicPermissions;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Une question multilingue : un contenu par langue disponible, une bonne réponse et une illustration partagées, un
 * statut. Les droits viennent du {@link Requester} et de son rôle dans l'équipe du sujet, lu dans le read model de
 * l'équipe.
 */
@Aggregate
public class QuestionAggregate {

    @AggregateIdentifier private String questionId;
    private String topicId;
    private String creatorId;
    private Map<Language, QuestionContent> contents = new EnumMap<>(Language.class);
    private QuestionChoice correctAnswer;
    private String imageUrl;
    private QuestionStatus status;
    private QuestionDifficulty difficulty;
    /** Dernière réactivation ou restauration : un signalement antérieur ne suspend plus. */
    private Instant moderationResetAt;

    protected QuestionAggregate() {}

    @CommandHandler
    public QuestionAggregate(QuestionCommand.CreateQuestionCommand command, TopicTeamRepositoryPort teams) {
        Requester requester = command.requester();
        if (!permissions(teams, command.topicId(), requester).canContribute()) {
            throw new TopicProblems.TopicNotOwnerProblem(command.topicId(), requester.userId());
        }
        validateContents(command.questionId(), command.contents(), command.correctAnswer());
        validateImageUrl(command.questionId(), command.imageUrl());
        AggregateLifecycle.apply(new QuestionEvent.QuestionCreatedEvent(command.questionId(), command.topicId(),
                Map.copyOf(command.contents()), command.correctAnswer(), blankToNull(command.imageUrl()),
                requester.userId(), Instant.now()));
    }

    @CommandHandler
    public void handle(QuestionCommand.EditQuestionCommand command, TopicTeamRepositoryPort teams) {
        requireEditor(teams, command.requester());
        QuestionPatch patch = command.patch();
        Map<Language, QuestionContent> nextContents = patch.applyTo(contents);
        QuestionChoice nextCorrect = patch.correctAnswer() == null ? correctAnswer : patch.correctAnswer();
        String nextImage = patch.imageUrl() == null ? imageUrl : blankToNull(patch.imageUrl());
        validateContents(questionId, nextContents, nextCorrect);
        validateImageUrl(questionId, nextImage);
        if (nextContents.equals(contents) && nextCorrect == correctAnswer && Objects.equals(nextImage, imageUrl)) {
            return;
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionEditedEvent(questionId, topicId, Map.copyOf(nextContents),
                nextCorrect, nextImage, command.requester().userId(), Instant.now()));
    }

    @CommandHandler
    public void handle(QuestionCommand.ApproveQuestionCommand command, TopicTeamRepositoryPort teams) {
        requireManager(teams, command.requester());
        if (status == QuestionStatus.ARCHIVED) {
            throw new QuestionProblems.QuestionNotFoundProblem(questionId);
        }
        if (status == QuestionStatus.APPROVED) {
            throw new QuestionProblems.QuestionAlreadyApprovedProblem(questionId);
        }
        changeStatus(QuestionStatus.APPROVED, null, null, null, command.requester());
    }

    @CommandHandler
    public void handle(QuestionCommand.RejectQuestionCommand command, TopicTeamRepositoryPort teams) {
        requireManager(teams, command.requester());
        if (status == QuestionStatus.REJECTED) {
            throw new QuestionProblems.QuestionAlreadyRejectedProblem(questionId);
        }
        changeStatus(QuestionStatus.REJECTED, command.reason(), null, null, command.requester());
    }

    @CommandHandler
    public void handle(QuestionCommand.ResubmitQuestionCommand command, TopicTeamRepositoryPort teams) {
        requireEditor(teams, command.requester());
        if (status == QuestionStatus.REJECTED) {
            changeStatus(QuestionStatus.PENDING, null, null, null, command.requester());
        }
    }

    @CommandHandler
    public void handle(QuestionCommand.SuspendQuestionCommand command) {
        requireStaff(command.requester());
        if (status != QuestionStatus.APPROVED) {
            return;
        }
        if (command.triggerReportedAt() != null && moderationResetAt != null
                && !command.triggerReportedAt().isAfter(moderationResetAt)) {
            // Rejeu d'un signalement antérieur à la dernière réactivation : ne pas re-suspendre.
            return;
        }
        validateNote(command.note());
        changeStatus(QuestionStatus.SUSPENDED, null, command.reason(), command.note(), command.requester());
    }

    @CommandHandler
    public void handle(QuestionCommand.ReinstateQuestionCommand command, TopicTeamRepositoryPort teams) {
        requireManager(teams, command.requester());
        if (status == QuestionStatus.SUSPENDED) {
            validateNote(command.note());
            changeStatus(QuestionStatus.APPROVED, null, null, command.note(), command.requester());
        }
    }

    @CommandHandler
    public void handle(QuestionCommand.ArchiveQuestionCommand command, TopicTeamRepositoryPort teams) {
        requireEditor(teams, command.requester());
        if (status != QuestionStatus.ARCHIVED) {
            validateNote(command.note());
            changeStatus(QuestionStatus.ARCHIVED, null, null, command.note(), command.requester());
        }
    }

    @CommandHandler
    public void handle(QuestionCommand.RestoreQuestionCommand command, TopicTeamRepositoryPort teams) {
        requireManager(teams, command.requester());
        if (status == QuestionStatus.ARCHIVED) {
            validateNote(command.note());
            changeStatus(QuestionStatus.PENDING, null, null, command.note(), command.requester());
        }
    }

    @CommandHandler
    public void handle(QuestionCommand.DeleteQuestionCommand command, TopicTeamRepositoryPort teams) {
        requireEditor(teams, command.requester());
        AggregateLifecycle.apply(new QuestionEvent.QuestionDeletedEvent(questionId, topicId,
                command.requester().userId(), Instant.now()));
    }

    /** Idempotent : le recalcul part à chaque réponse. */
    @CommandHandler
    public void handle(QuestionCommand.UpdateQuestionDifficultyCommand command) {
        if (!Objects.equals(difficulty, command.difficulty())) {
            AggregateLifecycle.apply(new QuestionEvent.QuestionDifficultyUpdatedEvent(questionId,
                    command.difficulty(), Instant.now()));
        }
    }

    @EventSourcingHandler
    public void on(QuestionEvent.QuestionCreatedEvent event) {
        questionId = event.questionId();
        topicId = event.topicId();
        creatorId = event.creatorId();
        contents = new EnumMap<>(Language.class);
        contents.putAll(event.contents());
        correctAnswer = event.correctAnswer();
        imageUrl = event.imageUrl();
        status = QuestionStatus.PENDING;
    }

    @EventSourcingHandler
    public void on(QuestionEvent.QuestionEditedEvent event) {
        contents = new EnumMap<>(Language.class);
        contents.putAll(event.contents());
        correctAnswer = event.correctAnswer();
        imageUrl = event.imageUrl();
    }

    @EventSourcingHandler
    public void on(QuestionEvent.QuestionStatusChangedEvent event) {
        boolean reset = event.previousStatus() == QuestionStatus.SUSPENDED && event.status() == QuestionStatus.APPROVED
                || event.previousStatus() == QuestionStatus.ARCHIVED;
        if (reset) {
            moderationResetAt = event.changedAt();
        }
        status = event.status();
    }

    @EventSourcingHandler
    public void on(QuestionEvent.QuestionDifficultyUpdatedEvent event) {
        difficulty = event.difficulty();
    }

    @EventSourcingHandler
    public void on(QuestionEvent.QuestionDeletedEvent event) {
        AggregateLifecycle.markDeleted();
    }

    QuestionStatus status() {
        return status;
    }

    private void changeStatus(QuestionStatus next, String reason, QuestionSuspensionReason suspensionReason,
                              String note, Requester requester) {
        AggregateLifecycle.apply(new QuestionEvent.QuestionStatusChangedEvent(questionId, topicId, next, status,
                reason, suspensionReason, note, requester.userId(), Instant.now()));
    }

    private static TopicPermissions permissions(TopicTeamRepositoryPort teams, String topicId, Requester requester) {
        return requester.permissions(requester.staff() ? null : teams.members(topicId).get(requester.userId()));
    }

    private void requireManager(TopicTeamRepositoryPort teams, Requester requester) {
        if (!permissions(teams, topicId, requester).canManage()) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId, requester.userId());
        }
    }

    /** Gestionnaire, ou membre auteur d'une question en attente ou rejetée. */
    private void requireEditor(TopicTeamRepositoryPort teams, Requester requester) {
        TopicPermissions permissions = permissions(teams, topicId, requester);
        boolean author = permissions.canContribute() && requester.userId().equals(creatorId)
                && (status == QuestionStatus.PENDING || status == QuestionStatus.REJECTED);
        if (!permissions.canManage() && !author) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId, requester.userId());
        }
    }

    private void requireStaff(Requester requester) {
        if (!requester.staff()) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId, requester.userId());
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private void validateNote(String note) {
        if (note != null && note.length() > QuestionReportRules.MAX_NOTE_LENGTH) {
            throw new QuestionProblems.QuestionNoteTooLongProblem(questionId, QuestionReportRules.MAX_NOTE_LENGTH);
        }
    }

    private static void validateImageUrl(String questionId, String imageUrl) {
        if (imageUrl != null && imageUrl.length() > QuestionRules.MAX_IMAGE_URL_LENGTH) {
            throw new QuestionProblems.QuestionImageUrlTooLongProblem(questionId, QuestionRules.MAX_IMAGE_URL_LENGTH);
        }
    }

    private static void validateContents(String questionId, Map<Language, QuestionContent> contents,
                                         QuestionChoice correctAnswer) {
        if (contents == null || contents.isEmpty()) {
            throw new QuestionProblems.QuestionContentsEmptyProblem(questionId);
        }
        contents.forEach((language, content) -> {
            if (language == null || content == null || content.language() != language) {
                throw new QuestionProblems.QuestionContentLanguageMismatchProblem(questionId, language,
                        content == null ? null : content.language());
            }
            if (content.text() == null || content.text().isBlank()) {
                throw new QuestionProblems.QuestionTextEmptyProblem(questionId);
            }
            if (content.text().length() > QuestionRules.MAX_TEXT_LENGTH) {
                throw new QuestionProblems.QuestionTextTooLongProblem(questionId, QuestionRules.MAX_TEXT_LENGTH);
            }
            if (content.imageAlt() != null && content.imageAlt().length() > QuestionRules.MAX_IMAGE_ALT_LENGTH) {
                throw new QuestionProblems.QuestionImageAltTooLongProblem(questionId,
                        QuestionRules.MAX_IMAGE_ALT_LENGTH);
            }
            if (content.answers() == null || content.answers().size() != 4) {
                throw new QuestionProblems.QuestionAnswersInvalidProblem(questionId);
            }
            if (correctAnswer == null || !content.answers().containsKey(correctAnswer)) {
                throw new QuestionProblems.QuestionCorrectAnswerMissingProblem(questionId);
            }
        });
    }
}
