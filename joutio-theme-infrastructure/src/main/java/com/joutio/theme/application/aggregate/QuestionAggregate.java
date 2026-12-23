package com.joutio.theme.application.aggregate;

import com.joutio.theme.application.port.out.CreationQuotaPort;
import com.joutio.theme.application.port.out.RequesterRightsPort;
import com.joutio.theme.application.port.out.TopicTeamPort;
import com.joutio.theme.domain.command.QuestionCommand;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.RequesterRights;
import com.joutio.theme.domain.model.TopicPermissions;
import com.joutio.theme.domain.model.TopicQuota;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventhandling.GenericEventMessage;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import org.jmolecules.ddd.types.AggregateRoot;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Objects;

/**
 * Une question multilingue : un contenu par langue, une bonne réponse et une illustration partagées, un statut. Les
 * droits d'un joueur dépendent de son rôle dans l'équipe du sujet ({@link TopicPermissions}), lu par
 * {@link TopicTeamPort} ; la suspension et la difficulté viennent du système. Les valeurs arrivent valides.
 */
@Aggregate
public class QuestionAggregate implements AggregateRoot<QuestionAggregate, QuestionIdentifier> {

    @AggregateIdentifier
    private QuestionIdentifier questionId;
    private TopicIdentifier topicId;
    private PlayerIdentifier creatorId;
    private QuestionContents contents;
    private QuestionChoice correctAnswer;
    private @Nullable MediaUrl imageUrl;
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

    /** Ajoute la question au sujet (membre de l'équipe). */
    @CommandHandler
    public QuestionAggregate(QuestionCommand.CreateQuestionCommand command,
                             TopicTeamPort team,
                             RequesterRightsPort rights,
                             CreationQuotaPort quotas) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        TopicTeamRole role = team.roleOf(command.topicId(), requester.playerId());
        if (!requester.permissions(role).canContribute()) {
            throw notOwner(command.topicId(), requester);
        }
        requireRoomForAQuestion(command.topicId(), requester, quotas);
        AggregateLifecycle.apply(new QuestionEvent.QuestionCreatedEvent(
                command.questionId(),
                command.topicId(),
                command.contents(),
                command.correctAnswer(),
                command.imageUrl(),
                requester.playerId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(QuestionCommand.UpdateQuestionContentCommand command,
                       TopicTeamPort team,
                       CreationQuotaPort quotas,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireEditor(requester, team);
        requireNotFrozen(requester, quotas);
        QuestionContent content = command.content();
        if (content.equals(contents.in(content.language()))) {
            return;
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionContentUpdatedEvent(
                questionId,
                topicId,
                content,
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(QuestionCommand.UpdateQuestionCorrectAnswerCommand command,
                       TopicTeamPort team,
                       CreationQuotaPort quotas,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireEditor(requester, team);
        requireNotFrozen(requester, quotas);
        if (command.correctAnswer() == correctAnswer) {
            return;
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionCorrectAnswerUpdatedEvent(
                questionId,
                topicId,
                command.correctAnswer(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(QuestionCommand.UpdateQuestionImageCommand command, TopicTeamPort team, CreationQuotaPort quotas,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireEditor(requester, team);
        requireNotFrozen(requester, quotas);
        if (Objects.equals(command.imageUrl(), imageUrl)) {
            return;
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionImageUpdatedEvent(
                questionId,
                topicId,
                command.imageUrl(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(QuestionCommand.ApproveQuestionCommand command, TopicTeamPort team, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester, team);
        if (status == QuestionStatus.ARCHIVED) {
            throw new QuestionProblems.QuestionNotFoundProblem(questionId.value());
        }
        if (status == QuestionStatus.APPROVED) {
            throw new QuestionProblems.QuestionAlreadyApprovedProblem(questionId.value());
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionApprovedEvent(
                questionId,
                topicId,
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(QuestionCommand.RejectQuestionCommand command, TopicTeamPort team, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester, team);
        if (status == QuestionStatus.REJECTED) {
            throw new QuestionProblems.QuestionAlreadyRejectedProblem(questionId.value());
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionRejectedEvent(
                questionId,
                topicId,
                command.reason(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(QuestionCommand.ResubmitQuestionCommand command, TopicTeamPort team, CreationQuotaPort quotas,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireEditor(requester, team);
        if (status != QuestionStatus.REJECTED) {
            return;
        }
        requireRoomForAQuestion(topicId, requester, quotas);
        AggregateLifecycle.apply(new QuestionEvent.QuestionResubmittedEvent(
                questionId,
                topicId,
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    /** Sans effet hors d'une question approuvée, ou pour un signalement antérieur à la dernière réactivation. */
    @CommandHandler
    public void handle(QuestionCommand.SuspendQuestionCommand command, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        if (!requester.staff()) {
            throw notOwner(topicId, requester);
        }
        if (status != QuestionStatus.APPROVED) {
            return;
        }
        if (reportedBeforeReset(command.triggerReportedAt())) {
            return;
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionSuspendedEvent(
                questionId,
                topicId,
                command.reason(),
                command.note(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(QuestionCommand.ReinstateQuestionCommand command, TopicTeamPort team, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester, team);
        if (status != QuestionStatus.SUSPENDED) {
            return;
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionReinstatedEvent(
                questionId,
                topicId,
                command.note(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(QuestionCommand.ArchiveQuestionCommand command, TopicTeamPort team, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireEditor(requester, team);
        if (status == QuestionStatus.ARCHIVED) {
            return;
        }
        AggregateLifecycle.apply(new QuestionEvent.QuestionArchivedEvent(
                questionId,
                topicId,
                command.note(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(QuestionCommand.RestoreQuestionCommand command, TopicTeamPort team, CreationQuotaPort quotas,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester, team);
        if (status != QuestionStatus.ARCHIVED) {
            return;
        }
        requireRoomForAQuestion(topicId, requester, quotas);
        AggregateLifecycle.apply(new QuestionEvent.QuestionRestoredEvent(
                questionId,
                topicId,
                command.note(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(QuestionCommand.DeleteQuestionCommand command, TopicTeamPort team, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireEditor(requester, team);
        AggregateLifecycle.apply(new QuestionEvent.QuestionDeletedEvent(
                questionId,
                topicId,
                command.requesterId(),
                GenericEventMessage.clock.instant()));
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
                GenericEventMessage.clock.instant()));
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionCreatedEvent event) {
        questionId = event.questionId();
        topicId = event.topicId();
        creatorId = event.creatorId();
        contents = event.contents();
        correctAnswer = event.correctAnswer();
        imageUrl = event.imageUrl();
        status = QuestionStatus.PENDING;
    }

    @EventSourcingHandler
    void on(QuestionEvent.QuestionContentUpdatedEvent event) {
        contents = contents.with(event.content());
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

    private void requireManager(RequesterRights requester, TopicTeamPort team) {
        if (!permissionsOf(requester, team).canManage()) {
            throw notOwner(topicId, requester);
        }
    }

    /** Gestionnaire, ou membre auteur d'une question en attente ou rejetée ({@link TopicPermissions#canEdit}). */
    private void requireEditor(RequesterRights requester, TopicTeamPort team) {
        if (!permissionsOf(requester, team).canEdit(requester.playerId(), creatorId, status)) {
            throw notOwner(topicId, requester);
        }
    }

    /**
     * Hors staff, une question qui occupe une place (création, retour en attente) demande un sujet non gelé et une
     * place libre dans le plafond de son créateur. Un sujet absent des faits recopiés (supprimé, ou créé à l'instant et
     * pas encore projeté) n'a pas de plafond.
     */
    private static void requireRoomForAQuestion(TopicIdentifier topicId,
                                                RequesterRights requester,
                                                CreationQuotaPort quotas) {
        if (requester.staff()) {
            return;
        }
        TopicQuota quota = quotas.quotaOf(topicId);
        if (quota != null) {
            quota.requireRoomForAQuestion();
        }
    }

    /** Hors staff, une question d'un sujet publié gelé ne se modifie plus. */
    private void requireNotFrozen(RequesterRights requester, CreationQuotaPort quotas) {
        if (requester.staff()) {
            return;
        }
        TopicQuota quota = quotas.quotaOf(topicId);
        if (quota != null) {
            quota.requireNotFrozen();
        }
    }

    /** Les droits du demandeur, selon son rôle dans l'équipe du sujet. */
    private TopicPermissions permissionsOf(RequesterRights requester, TopicTeamPort team) {
        TopicTeamRole role = team.roleOf(topicId, requester.playerId());
        return requester.permissions(role);
    }

    private static TopicProblems.TopicNotOwnerProblem notOwner(TopicIdentifier topicId, RequesterRights requester) {
        return new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
    }
}
