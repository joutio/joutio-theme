package com.joutio.theme.domain.aggregate;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.command.QuestionCommand;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionReportRules;
import com.joutio.theme.domain.model.QuestionRules;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicPermissions;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import org.jmolecules.ddd.types.AggregateRoot;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Une question multilingue : un contenu par langue, une bonne réponse et une illustration partagées, un statut. Les
 * commandes d'un joueur arrivent par {@code QuestionCommandHandler}, avec le rôle du demandeur dans l'équipe du sujet
 * ({@link TopicPermissions}) ; la suspension et la difficulté viennent du système.
 */
@Aggregate
public class QuestionAggregate implements AggregateRoot<QuestionAggregate, QuestionIdentifier> {

    @AggregateIdentifier
    private QuestionIdentifier questionId;
    private TopicIdentifier topicId;
    private PlayerIdentifier creatorId;
    private final Map<Language, QuestionContent> contents = new EnumMap<>(Language.class);
    private QuestionChoice correctAnswer;
    private @Nullable String imageUrl;
    private QuestionStatus status;
    private @Nullable QuestionDifficulty difficulty;
    /** Dernière réactivation ou restauration : un signalement antérieur ne suspend plus. */
    private @Nullable Instant moderationResetAt;

    protected QuestionAggregate() {
    }

    @Override
    public QuestionIdentifier getId() {
        return questionId;
    }

    /** Le sujet de la question, pour lire le rôle du demandeur dans son équipe. */
    public TopicIdentifier topicId() {
        return topicId;
    }

    /** Ajoute la question au sujet (membre de l'équipe) ; {@code role} : le rôle du demandeur dans l'équipe. */
    public QuestionAggregate(QuestionCommand.CreateQuestionCommand command, @Nullable TopicTeamRole role) {
        QuestionIdentifier questionId = command.questionId();
        Requester requester = command.requester();
        requireContributor(command.topicId(), requester, role);
        requireContents(questionId, command.contents(), command.correctAnswer());
        String imageUrl = requireImageUrl(questionId, command.imageUrl());

        AggregateLifecycle.apply(new QuestionEvent.QuestionCreatedEvent(
                questionId,
                command.topicId(),
                Map.copyOf(command.contents()),
                command.correctAnswer(),
                imageUrl,
                requester.playerId(),
                command.createdAt()));
    }

    public void updateContent(QuestionCommand.UpdateQuestionContentCommand command, @Nullable TopicTeamRole role) {
        requireEditor(command.requester(), role);
        QuestionContent content = command.content();
        requireContent(questionId, content.language(), content, correctAnswer);
        if (content.equals(contents.get(content.language()))) {
            return;
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionContentUpdatedEvent(
                questionId,
                topicId,
                content,
                command.requester().playerId(),
                command.updatedAt()));
    }

    public void updateCorrectAnswer(QuestionCommand.UpdateQuestionCorrectAnswerCommand command,
                                    @Nullable TopicTeamRole role) {
        requireEditor(command.requester(), role);
        requireContents(questionId, contents, command.correctAnswer());
        if (command.correctAnswer() == correctAnswer) {
            return;
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionCorrectAnswerUpdatedEvent(
                questionId,
                topicId,
                command.correctAnswer(),
                command.requester().playerId(),
                command.updatedAt()));
    }

    public void updateImage(QuestionCommand.UpdateQuestionImageCommand command, @Nullable TopicTeamRole role) {
        requireEditor(command.requester(), role);
        String next = requireImageUrl(questionId, command.imageUrl());
        if (Objects.equals(next, imageUrl)) {
            return;
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionImageUpdatedEvent(
                questionId,
                topicId,
                next,
                command.requester().playerId(),
                command.updatedAt()));
    }

    public void approve(QuestionCommand.ApproveQuestionCommand command, @Nullable TopicTeamRole role) {
        requireManager(command.requester(), role);
        if (status == QuestionStatus.ARCHIVED) {
            throw new QuestionProblems.QuestionNotFoundProblem(questionId.value());
        }
        if (status == QuestionStatus.APPROVED) {
            throw new QuestionProblems.QuestionAlreadyApprovedProblem(questionId.value());
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionApprovedEvent(
                questionId,
                topicId,
                command.requester().playerId(),
                command.approvedAt()));
    }

    public void reject(QuestionCommand.RejectQuestionCommand command, @Nullable TopicTeamRole role) {
        requireManager(command.requester(), role);
        if (status == QuestionStatus.REJECTED) {
            throw new QuestionProblems.QuestionAlreadyRejectedProblem(questionId.value());
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionRejectedEvent(
                questionId,
                topicId,
                command.reason(),
                command.requester().playerId(),
                command.rejectedAt()));
    }

    public void resubmit(QuestionCommand.ResubmitQuestionCommand command, @Nullable TopicTeamRole role) {
        requireEditor(command.requester(), role);
        if (status != QuestionStatus.REJECTED) {
            return;
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionResubmittedEvent(
                questionId,
                topicId,
                command.requester().playerId(),
                command.resubmittedAt()));
    }

    /** Sans effet hors d'une question approuvée, ou pour un signalement antérieur à la dernière réactivation. */
    @CommandHandler
    public void handle(QuestionCommand.SuspendQuestionCommand command) {
        requireStaff(command.requester());
        if (status != QuestionStatus.APPROVED) {
            return;
        }
        if (reportedBeforeReset(command.triggerReportedAt())) {
            return;
        }
        requireNote(command.note());
        AggregateLifecycle.apply(new QuestionEvent.QuestionSuspendedEvent(
                questionId,
                topicId,
                command.reason(),
                command.note(),
                command.requester().playerId(),
                command.suspendedAt()));
    }

    public void reinstate(QuestionCommand.ReinstateQuestionCommand command, @Nullable TopicTeamRole role) {
        requireManager(command.requester(), role);
        if (status != QuestionStatus.SUSPENDED) {
            return;
        }
        requireNote(command.note());
        AggregateLifecycle.apply(new QuestionEvent.QuestionReinstatedEvent(
                questionId,
                topicId,
                command.note(),
                command.requester().playerId(),
                command.reinstatedAt()));
    }

    public void archive(QuestionCommand.ArchiveQuestionCommand command, @Nullable TopicTeamRole role) {
        requireEditor(command.requester(), role);
        if (status == QuestionStatus.ARCHIVED) {
            return;
        }
        requireNote(command.note());
        AggregateLifecycle.apply(new QuestionEvent.QuestionArchivedEvent(
                questionId,
                topicId,
                command.note(),
                command.requester().playerId(),
                command.archivedAt()));
    }

    public void restore(QuestionCommand.RestoreQuestionCommand command, @Nullable TopicTeamRole role) {
        requireManager(command.requester(), role);
        if (status != QuestionStatus.ARCHIVED) {
            return;
        }
        requireNote(command.note());
        AggregateLifecycle.apply(new QuestionEvent.QuestionRestoredEvent(
                questionId,
                topicId,
                command.note(),
                command.requester().playerId(),
                command.restoredAt()));
    }

    public void delete(QuestionCommand.DeleteQuestionCommand command, @Nullable TopicTeamRole role) {
        requireEditor(command.requester(), role);
        AggregateLifecycle.apply(new QuestionEvent.QuestionDeletedEvent(
                questionId,
                topicId,
                command.requester().playerId(),
                command.deletedAt()));
    }

    /** Idempotente : le recalcul part à chaque réponse. */
    @CommandHandler
    public void handle(QuestionCommand.UpdateQuestionDifficultyCommand command) {
        if (command.difficulty() == difficulty) {
            return;
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionDifficultyUpdatedEvent(
                questionId,
                topicId,
                command.difficulty(),
                command.updatedAt()));
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionCreatedEvent event) {
        questionId = event.questionId();
        topicId = event.topicId();
        creatorId = event.creatorId();
        contents.putAll(event.contents());
        correctAnswer = event.correctAnswer();
        imageUrl = event.imageUrl();
        status = QuestionStatus.PENDING;
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionContentUpdatedEvent event) {
        contents.put(event.content().language(), event.content());
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionCorrectAnswerUpdatedEvent event) {
        correctAnswer = event.correctAnswer();
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionImageUpdatedEvent event) {
        imageUrl = event.imageUrl();
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionApprovedEvent event) {
        status = QuestionStatus.APPROVED;
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionRejectedEvent event) {
        status = QuestionStatus.REJECTED;
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionResubmittedEvent event) {
        status = QuestionStatus.PENDING;
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionSuspendedEvent event) {
        status = QuestionStatus.SUSPENDED;
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionReinstatedEvent event) {
        status = QuestionStatus.APPROVED;
        moderationResetAt = event.reinstatedAt();
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionArchivedEvent event) {
        status = QuestionStatus.ARCHIVED;
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionRestoredEvent event) {
        status = QuestionStatus.PENDING;
        moderationResetAt = event.restoredAt();
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionDifficultyUpdatedEvent event) {
        difficulty = event.difficulty();
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionDeletedEvent event) {
        AggregateLifecycle.markDeleted();
    }

    private boolean reportedBeforeReset(@Nullable Instant reportedAt) {
        if (reportedAt == null || moderationResetAt == null) {
            return false;
        }
        return !reportedAt.isAfter(moderationResetAt);
    }

    private void requireManager(Requester requester, @Nullable TopicTeamRole role) {
        if (!requester.permissions(role).canManage()) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
        }
    }

    /** Gestionnaire, ou membre auteur d'une question en attente ou rejetée. */
    private void requireEditor(Requester requester, @Nullable TopicTeamRole role) {
        TopicPermissions permissions = requester.permissions(role);
        if (permissions.canManage()) {
            return;
        }
        boolean author = creatorId.equals(requester.playerId());
        boolean editable = status == QuestionStatus.PENDING || status == QuestionStatus.REJECTED;
        if (!permissions.canContribute() || !author || !editable) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
        }
    }

    private void requireStaff(Requester requester) {
        if (!requester.staff()) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
        }
    }

    private void requireNote(@Nullable String note) {
        if (note != null && note.length() > QuestionReportRules.MAX_NOTE_LENGTH) {
            throw new QuestionProblems.QuestionNoteTooLongProblem(
                    questionId.value(),
                    QuestionReportRules.MAX_NOTE_LENGTH);
        }
    }

    private static void requireContributor(TopicIdentifier topicId, Requester requester,
                                           @Nullable TopicTeamRole role) {
        if (!requester.permissions(role).canContribute()) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
        }
    }

    /** Une URL vide s'efface ({@code null}). */
    private static @Nullable String requireImageUrl(QuestionIdentifier questionId, @Nullable String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return null;
        }
        if (imageUrl.length() > QuestionRules.MAX_IMAGE_URL_LENGTH) {
            throw new QuestionProblems.QuestionImageUrlTooLongProblem(
                    questionId.value(),
                    QuestionRules.MAX_IMAGE_URL_LENGTH);
        }
        return imageUrl;
    }

    private static void requireContents(QuestionIdentifier questionId, Map<Language, QuestionContent> contents,
                                        QuestionChoice correctAnswer) {
        if (contents == null || contents.isEmpty()) {
            throw new QuestionProblems.QuestionContentsEmptyProblem(questionId.value());
        }
        for (Map.Entry<Language, QuestionContent> entry : contents.entrySet()) {
            requireContent(questionId, entry.getKey(), entry.getValue(), correctAnswer);
        }
    }

    /** Texte présent et court, 4 réponses dont la bonne, description de l'image courte. */
    private static void requireContent(QuestionIdentifier questionId, Language language, QuestionContent content,
                                       QuestionChoice correctAnswer) {
        if (language == null || content == null || content.language() != language) {
            Language contentLanguage = null;
            if (content != null) {
                contentLanguage = content.language();
            }
            throw new QuestionProblems.QuestionContentLanguageMismatchProblem(
                    questionId.value(),
                    language,
                    contentLanguage);
        }
        if (content.text() == null || content.text().isBlank()) {
            throw new QuestionProblems.QuestionTextEmptyProblem(questionId.value());
        }
        if (content.text().length() > QuestionRules.MAX_TEXT_LENGTH) {
            throw new QuestionProblems.QuestionTextTooLongProblem(questionId.value(), QuestionRules.MAX_TEXT_LENGTH);
        }
        if (content.imageAlt() != null && content.imageAlt().length() > QuestionRules.MAX_IMAGE_ALT_LENGTH) {
            throw new QuestionProblems.QuestionImageAltTooLongProblem(
                    questionId.value(),
                    QuestionRules.MAX_IMAGE_ALT_LENGTH);
        }
        if (content.answers().size() != QuestionChoice.values().length) {
            throw new QuestionProblems.QuestionAnswersInvalidProblem(questionId.value());
        }
        if (correctAnswer == null || !content.answers().containsKey(correctAnswer)) {
            throw new QuestionProblems.QuestionCorrectAnswerMissingProblem(questionId.value());
        }
    }
}
