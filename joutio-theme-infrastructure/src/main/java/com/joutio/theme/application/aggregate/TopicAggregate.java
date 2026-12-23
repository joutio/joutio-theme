package com.joutio.theme.application.aggregate;

import com.joutio.theme.application.port.out.CreationQuotaPort;
import com.joutio.theme.application.port.out.PlayableQuestionsPort;
import com.joutio.theme.application.port.out.RequesterRightsPort;
import com.joutio.theme.domain.command.TopicCommand;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.PlayableQuestions;
import com.joutio.theme.domain.model.RequesterRights;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDescriptions;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicPermissions;
import com.joutio.theme.domain.model.TopicQuota;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeam;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicTitles;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventhandling.GenericEventMessage;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import org.jmolecules.ddd.types.AggregateRoot;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * Un sujet : ses champs éditables, son statut (brouillon, publié, fermé) et son équipe ({@link TopicTeam}). Les
 * valeurs arrivent valides ; l'agrégat vérifie les droits du demandeur, lus côté commande ({@link RequesterRights},
 * {@link TopicPermissions}), et les transitions, et n'émet aucun fait quand rien ne change.
 */
@Aggregate
public class TopicAggregate implements AggregateRoot<TopicAggregate, TopicIdentifier> {

    @AggregateIdentifier
    private TopicIdentifier topicId;
    private TopicNames names;
    private TopicDescriptions descriptions;
    private TopicCategory category;
    private @Nullable MediaUrl bannerUrl;
    private @Nullable MediaUrl pictogramUrl;
    private TopicTitles titles;
    private boolean official;
    private TopicStatus status;
    private boolean closed;
    private TopicTeam team;

    protected TopicAggregate() {
    }

    @Override
    public TopicIdentifier getId() {
        return topicId;
    }

    @CommandHandler
    public TopicAggregate(TopicCommand.CreateTopicCommand command, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        if (command.official() && !requester.staff()) {
            throw notOwner(command.topicId(), requester);
        }
        AggregateLifecycle.apply(new TopicEvent.TopicCreatedEvent(
                command.topicId(),
                command.requesterId(),
                command.names(),
                command.descriptions(),
                command.category(),
                command.bannerUrl(),
                command.pictogramUrl(),
                command.titles(),
                command.official(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicNameCommand command,
                       CreationQuotaPort quotas,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester);
        requireNotFrozen(requester, quotas);
        if (command.name().equals(names.in(command.language()))) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicNameUpdatedEvent(
                topicId,
                command.language(),
                command.name(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicDescriptionCommand command, CreationQuotaPort quotas,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester);
        requireNotFrozen(requester, quotas);
        if (Objects.equals(command.description(), descriptions.in(command.language()))) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicDescriptionUpdatedEvent(
                topicId,
                command.language(),
                command.description(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicCategoryCommand command, CreationQuotaPort quotas,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester);
        requireNotFrozen(requester, quotas);
        if (command.category() == category) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicCategoryUpdatedEvent(
                topicId,
                command.category(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicBannerCommand command,
                       CreationQuotaPort quotas,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester);
        requireNotFrozen(requester, quotas);
        if (Objects.equals(command.bannerUrl(), bannerUrl)) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicBannerUpdatedEvent(
                topicId,
                command.bannerUrl(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicPictogramCommand command, CreationQuotaPort quotas,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester);
        requireNotFrozen(requester, quotas);
        if (Objects.equals(command.pictogramUrl(), pictogramUrl)) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicPictogramUpdatedEvent(
                topicId,
                command.pictogramUrl(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicTitlesCommand command,
                       CreationQuotaPort quotas,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester);
        requireNotFrozen(requester, quotas);
        if (command.titles().equals(titles.in(command.language()))) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicTitlesUpdatedEvent(
                topicId,
                command.language(),
                command.titles(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicOfficialCommand command, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireStaff(requester);
        if (command.official() == official) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicOfficialUpdatedEvent(
                topicId,
                command.official(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    /** Publie le brouillon, s'il a assez de questions jouables et tient dans le plan de son créateur. */
    @CommandHandler
    public void handle(TopicCommand.PublishTopicCommand command,
                       PlayableQuestionsPort playableQuestionsPort,
                       CreationQuotaPort quotas, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester);
        if (status != TopicStatus.DRAFT) {
            throw new TopicProblems.TopicNotInDraftProblem(topicId.value());
        }
        if (closed) {
            throw new TopicProblems.TopicClosedProblem(topicId.value());
        }
        PlayableQuestions playableQuestions = playableQuestionsPort.count(topicId);
        if (!playableQuestions.enough()) {
            throw new QuestionProblems.NotEnoughApprovedQuestionsProblem(
                    topicId.value(),
                    playableQuestions.count(),
                    PlayableQuestions.MINIMUM);
        }
        if (!requester.staff()) {
            quotaOf(quotas).requireRoomToPublish();
        }
        AggregateLifecycle.apply(new TopicEvent.TopicPublishedEvent(
                topicId,
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    /** Repasse le sujet publié en brouillon, avec ses questions jouables restantes ; sans effet sur un brouillon. */
    @CommandHandler
    public void handle(TopicCommand.UnpublishTopicCommand command, PlayableQuestionsPort playableQuestionsPort,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester);
        if (status != TopicStatus.PUBLISHED) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicUnpublishedEvent(
                topicId,
                team.creator(),
                command.reason(),
                playableQuestionsPort.count(topicId),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(TopicCommand.CloseTopicCommand command, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireStaff(requester);
        if (closed) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicClosedEvent(
                topicId,
                command.reason(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(TopicCommand.ReopenTopicCommand command, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireStaff(requester);
        if (!closed) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicReopenedEvent(
                topicId,
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    /** Un brouillon seulement, par son créateur. */
    @CommandHandler
    public void handle(TopicCommand.DeleteTopicCommand command, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        if (!requester.staff() && !team.isCreator(requester.playerId())) {
            throw notOwner(topicId, requester);
        }
        if (status != TopicStatus.DRAFT) {
            throw new TopicProblems.TopicNotInDraftProblem(topicId.value());
        }
        AggregateLifecycle.apply(new TopicEvent.TopicDeletedEvent(
                topicId,
                requester.playerId(),
                GenericEventMessage.clock.instant()));
    }

    /** Idempotente : un membre déjà dans l'équipe n'est pas ajouté de nouveau, son rôle se change à part. */
    @CommandHandler
    public void handle(TopicCommand.AddTopicMemberCommand command, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        TopicPermissions permissions = requireManager(requester);
        if (!permissions.canAddMembers()) {
            throw new TopicProblems.TopicPremiumRequiredProblem(topicId.value());
        }
        requireAssignable(requester, command.memberId(), command.role(), rights);
        if (team.includes(command.memberId())) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicMemberAddedEvent(
                topicId,
                command.memberId(),
                command.role(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicMemberRoleCommand command, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester);
        TopicTeamRole current = team.roleOf(command.memberId());
        if (current == null) {
            throw new TopicProblems.TopicMemberNotFoundProblem(topicId.value(), command.memberId().value());
        }
        requireAssignable(requester, command.memberId(), command.role(), rights);
        if (current == command.role()) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicMemberRoleUpdatedEvent(
                topicId,
                command.memberId(),
                command.role(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    public void handle(TopicCommand.RemoveTopicMemberCommand command, RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester);
        if (team.isCreator(command.memberId())) {
            throw notOwner(topicId, requester);
        }
        if (!team.includes(command.memberId())) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicMemberRemovedEvent(
                topicId,
                command.memberId(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicCreatedEvent event) {
        topicId = event.topicId();
        names = event.names();
        descriptions = event.descriptions();
        category = event.category();
        bannerUrl = event.bannerUrl();
        pictogramUrl = event.pictogramUrl();
        titles = event.titles();
        official = event.official();
        status = TopicStatus.DRAFT;
        team = TopicTeam.createdBy(event.creatorId());
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicNameUpdatedEvent event) {
        names = names.with(event.language(), event.name());
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicDescriptionUpdatedEvent event) {
        descriptions = descriptions.with(event.language(), event.description());
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicCategoryUpdatedEvent event) {
        category = event.category();
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicBannerUpdatedEvent event) {
        bannerUrl = event.bannerUrl();
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicPictogramUpdatedEvent event) {
        pictogramUrl = event.pictogramUrl();
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicTitlesUpdatedEvent event) {
        titles = titles.with(event.language(), event.titles());
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicOfficialUpdatedEvent event) {
        official = event.official();
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicPublishedEvent event) {
        status = TopicStatus.PUBLISHED;
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicUnpublishedEvent event) {
        status = TopicStatus.DRAFT;
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicClosedEvent event) {
        status = TopicStatus.DRAFT;
        closed = true;
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicReopenedEvent event) {
        closed = false;
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicDeletedEvent event) {
        AggregateLifecycle.markDeleted();
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicMemberAddedEvent event) {
        team = team.with(event.memberId(), event.role());
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicMemberRoleUpdatedEvent event) {
        team = team.with(event.memberId(), event.role());
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicMemberRemovedEvent event) {
        team = team.without(event.memberId());
    }

    private TopicPermissions requireManager(RequesterRights requester) {
        TopicPermissions permissions = requester.permissions(team.roleOf(requester.playerId()));
        if (!permissions.canManage()) {
            throw notOwner(topicId, requester);
        }
        return permissions;
    }

    /** Hors staff, un sujet publié gelé ne se modifie plus ({@link TopicQuota#requireNotFrozen}). */
    private void requireNotFrozen(RequesterRights requester, CreationQuotaPort quotas) {
        if (!requester.staff()) {
            quotaOf(quotas).requireNotFrozen();
        }
    }

    private TopicQuota quotaOf(CreationQuotaPort quotas) {
        return quotas.quotaOf(topicId, team.creator(), status);
    }

    private void requireStaff(RequesterRights requester) {
        if (!requester.staff()) {
            throw notOwner(topicId, requester);
        }
    }

    /** Le rôle se donne selon les règles de l'équipe ; un rôle Premium demande un membre Premium. */
    private void requireAssignable(RequesterRights requester, PlayerIdentifier memberId, TopicTeamRole role,
                                   RequesterRightsPort rights) {
        if (!team.assignable(memberId, role)) {
            throw notOwner(topicId, requester);
        }
        if (role.requiresPremium() && !rights.rightsOf(memberId).plan().premium()) {
            throw new TopicProblems.TopicPremiumRequiredProblem(topicId.value());
        }
    }

    private static TopicProblems.TopicNotOwnerProblem notOwner(TopicIdentifier topicId, RequesterRights requester) {
        return new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
    }
}
