package com.joutio.theme.domain.aggregate;

import com.joutio.theme.domain.command.TopicCommand;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.PlayableQuestions;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDescriptions;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicPermissions;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeam;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicTitles;
import com.joutio.theme.domain.port.out.PlayableQuestionsPort;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import org.jmolecules.ddd.types.AggregateRoot;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * Un sujet : ses champs éditables, son statut (brouillon, publié, fermé) et son équipe ({@link TopicTeam}). Les
 * valeurs arrivent valides ; l'agrégat vérifie les droits du {@link Requester} ({@link TopicPermissions}) et les
 * transitions, et n'émet aucun fait quand rien ne change.
 */
@Aggregate
public class TopicAggregate implements AggregateRoot<TopicAggregate, TopicIdentifier> {

    @AggregateIdentifier
    private TopicIdentifier topicId;
    private TopicNames names;
    private TopicDescriptions descriptions;
    private TopicCategory category;
    private @Nullable MediaUrl imageUrl;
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
    public TopicAggregate(TopicCommand.CreateTopicCommand command) {
        if (command.official() && !command.requester().staff()) {
            throw notOwner(command.topicId(), command.requester());
        }
        AggregateLifecycle.apply(new TopicEvent.TopicCreatedEvent(
                command.topicId(),
                command.requester().playerId(),
                command.names(),
                command.descriptions(),
                command.category(),
                command.imageUrl(),
                command.pictogramUrl(),
                command.titles(),
                command.official(),
                command.createdAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicNameCommand command) {
        requireManager(command.requester());
        if (command.name().equals(names.in(command.language()))) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicNameUpdatedEvent(
                topicId,
                command.language(),
                command.name(),
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicDescriptionCommand command) {
        requireManager(command.requester());
        if (Objects.equals(command.description(), descriptions.in(command.language()))) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicDescriptionUpdatedEvent(
                topicId,
                command.language(),
                command.description(),
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicCategoryCommand command) {
        requireManager(command.requester());
        if (command.category() == category) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicCategoryUpdatedEvent(
                topicId,
                command.category(),
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicImageCommand command) {
        requireManager(command.requester());
        if (Objects.equals(command.imageUrl(), imageUrl)) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicImageUpdatedEvent(
                topicId,
                command.imageUrl(),
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicBannerCommand command) {
        requireManager(command.requester());
        if (Objects.equals(command.bannerUrl(), bannerUrl)) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicBannerUpdatedEvent(
                topicId,
                command.bannerUrl(),
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicPictogramCommand command) {
        requireManager(command.requester());
        if (Objects.equals(command.pictogramUrl(), pictogramUrl)) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicPictogramUpdatedEvent(
                topicId,
                command.pictogramUrl(),
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicTitlesCommand command) {
        requireManager(command.requester());
        if (command.titles().equals(titles.in(command.language()))) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicTitlesUpdatedEvent(
                topicId,
                command.language(),
                command.titles(),
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicOfficialCommand command) {
        requireStaff(command.requester());
        if (command.official() == official) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicOfficialUpdatedEvent(
                topicId,
                command.official(),
                command.requester().playerId(),
                command.updatedAt()));
    }

    /** Publie le brouillon, s'il a assez de questions jouables. */
    @CommandHandler
    public void handle(TopicCommand.PublishTopicCommand command, PlayableQuestionsPort playableQuestionsPort) {
        requireManager(command.requester());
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
        AggregateLifecycle.apply(new TopicEvent.TopicPublishedEvent(
                topicId,
                command.requester().playerId(),
                command.publishedAt()));
    }

    /** Repasse le sujet publié en brouillon, avec ses questions jouables restantes ; sans effet sur un brouillon. */
    @CommandHandler
    public void handle(TopicCommand.UnpublishTopicCommand command, PlayableQuestionsPort playableQuestionsPort) {
        requireManager(command.requester());
        if (status != TopicStatus.PUBLISHED) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicUnpublishedEvent(
                topicId,
                team.creator(),
                command.reason(),
                playableQuestionsPort.count(topicId),
                command.requester().playerId(),
                command.unpublishedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.CloseTopicCommand command) {
        requireStaff(command.requester());
        if (closed) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicClosedEvent(
                topicId,
                command.reason(),
                command.requester().playerId(),
                command.closedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.ReopenTopicCommand command) {
        requireStaff(command.requester());
        if (!closed) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicReopenedEvent(
                topicId,
                command.requester().playerId(),
                command.reopenedAt()));
    }

    /** Un brouillon seulement, par son créateur. */
    @CommandHandler
    public void handle(TopicCommand.DeleteTopicCommand command) {
        Requester requester = command.requester();
        if (!requester.staff() && !team.isCreator(requester.playerId())) {
            throw notOwner(topicId, requester);
        }
        if (status != TopicStatus.DRAFT) {
            throw new TopicProblems.TopicNotInDraftProblem(topicId.value());
        }
        AggregateLifecycle.apply(new TopicEvent.TopicDeletedEvent(
                topicId,
                requester.playerId(),
                command.deletedAt()));
    }

    /** Idempotente : un membre déjà dans l'équipe n'est pas ajouté de nouveau, son rôle se change à part. */
    @CommandHandler
    public void handle(TopicCommand.AddTopicMemberCommand command) {
        TopicPermissions permissions = requireManager(command.requester());
        if (!permissions.canAddMembers()) {
            throw new TopicProblems.TopicPremiumRequiredProblem(topicId.value());
        }
        requireAssignable(command.requester(), command.memberId(), command.role(), command.memberPremium());
        if (team.includes(command.memberId())) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicMemberAddedEvent(
                topicId,
                command.memberId(),
                command.role(),
                command.requester().playerId(),
                command.addedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicMemberRoleCommand command) {
        requireManager(command.requester());
        TopicTeamRole current = team.roleOf(command.memberId());
        if (current == null) {
            throw new TopicProblems.TopicMemberNotFoundProblem(topicId.value(), command.memberId().value());
        }
        requireAssignable(command.requester(), command.memberId(), command.role(), command.memberPremium());
        if (current == command.role()) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicMemberRoleUpdatedEvent(
                topicId,
                command.memberId(),
                command.role(),
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.RemoveTopicMemberCommand command) {
        requireManager(command.requester());
        if (team.isCreator(command.memberId())) {
            throw notOwner(topicId, command.requester());
        }
        if (!team.includes(command.memberId())) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicMemberRemovedEvent(
                topicId,
                command.memberId(),
                command.requester().playerId(),
                command.removedAt()));
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicCreatedEvent event) {
        topicId = event.topicId();
        names = event.names();
        descriptions = event.descriptions();
        category = event.category();
        imageUrl = event.imageUrl();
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
    void on(TopicEvent.TopicImageUpdatedEvent event) {
        imageUrl = event.imageUrl();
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

    private TopicPermissions requireManager(Requester requester) {
        TopicPermissions permissions = requester.permissions(team.roleOf(requester.playerId()));
        if (!permissions.canManage()) {
            throw notOwner(topicId, requester);
        }
        return permissions;
    }

    private void requireStaff(Requester requester) {
        if (!requester.staff()) {
            throw notOwner(topicId, requester);
        }
    }

    /** Le rôle se donne selon les règles de l'équipe ; un rôle Premium demande un membre Premium. */
    private void requireAssignable(Requester requester, PlayerIdentifier memberId, TopicTeamRole role,
                                   boolean memberPremium) {
        if (!team.assignable(memberId, role)) {
            throw notOwner(topicId, requester);
        }
        if (role.requiresPremium() && !memberPremium) {
            throw new TopicProblems.TopicPremiumRequiredProblem(topicId.value());
        }
    }

    private static TopicProblems.TopicNotOwnerProblem notOwner(TopicIdentifier topicId, Requester requester) {
        return new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
    }
}
