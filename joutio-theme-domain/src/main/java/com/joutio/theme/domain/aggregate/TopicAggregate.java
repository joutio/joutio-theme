package com.joutio.theme.domain.aggregate;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.command.TopicCommand;
import com.joutio.theme.domain.entity.TopicMemberEntity;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicPermissions;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicTitles;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import org.jmolecules.ddd.types.AggregateRoot;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import static com.joutio.theme.domain.model.TopicRules.MAX_BANNER_URL_LENGTH;
import static com.joutio.theme.domain.model.TopicRules.MAX_DESCRIPTION_LENGTH;
import static com.joutio.theme.domain.model.TopicRules.MAX_IMAGE_URL_LENGTH;
import static com.joutio.theme.domain.model.TopicRules.MAX_NAME_LENGTH;
import static com.joutio.theme.domain.model.TopicRules.MAX_PICTOGRAM_URL_LENGTH;
import static com.joutio.theme.domain.model.TopicRules.MIN_QUESTIONS_TO_PUBLISH;

/**
 * Un sujet : ses champs éditables, son statut (brouillon, publié, fermé) et son équipe ({@link TopicMemberEntity}).
 * Les droits viennent du {@link Requester} de chaque commande et du rôle qu'il tient dans l'équipe
 * ({@link TopicPermissions}). Les champs sont gardés pour n'émettre aucun fait quand rien ne change.
 */
@Aggregate
public class TopicAggregate implements AggregateRoot<TopicAggregate, TopicIdentifier> {

    @AggregateIdentifier
    private TopicIdentifier topicId;
    private PlayerIdentifier creatorId;
    private final Map<Language, String> names = new EnumMap<>(Language.class);
    private final Map<Language, String> descriptions = new EnumMap<>(Language.class);
    private TopicCategory category;
    private @Nullable String imageUrl;
    private @Nullable String bannerUrl;
    private @Nullable String pictogramUrl;
    private final Map<Language, Map<String, String>> titles = new EnumMap<>(Language.class);
    private boolean official;
    private TopicStatus status;
    private boolean closed;
    private final Map<PlayerIdentifier, TopicMemberEntity> members = new HashMap<>();

    protected TopicAggregate() {
    }

    @Override
    public TopicIdentifier getId() {
        return topicId;
    }

    @CommandHandler
    public TopicAggregate(TopicCommand.CreateTopicCommand command) {
        TopicIdentifier topicId = command.topicId();
        Requester requester = command.requester();
        if (command.official()) {
            requireStaff(topicId, requester);
        }
        Map<Language, String> names = requireNames(topicId, command.names());
        Map<Language, String> descriptions = requireDescriptions(topicId, command.descriptions());
        requireCategory(topicId, command.category());
        String imageUrl = requireUrl(command.imageUrl(), MAX_IMAGE_URL_LENGTH,
                () -> new TopicProblems.TopicImageUrlTooLongProblem(topicId.value(), MAX_IMAGE_URL_LENGTH));
        String pictogramUrl = requireUrl(command.pictogramUrl(), MAX_PICTOGRAM_URL_LENGTH,
                () -> new TopicProblems.TopicPictogramUrlTooLongProblem(topicId.value(), MAX_PICTOGRAM_URL_LENGTH));
        Map<Language, Map<String, String>> titles = requireTitles(topicId, command.titles());

        AggregateLifecycle.apply(new TopicEvent.TopicCreatedEvent(
                topicId,
                requester.playerId(),
                names,
                descriptions,
                command.category(),
                imageUrl,
                pictogramUrl,
                titles,
                command.official(),
                command.createdAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicNameCommand command) {
        requireManager(command.requester());
        String name = requireName(topicId, command.name());
        if (name.equals(names.get(command.language()))) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicNameUpdatedEvent(
                topicId,
                command.language(),
                name,
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicDescriptionCommand command) {
        requireManager(command.requester());
        String description = requireDescription(topicId, command.description());
        if (Objects.equals(description, descriptions.get(command.language()))) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicDescriptionUpdatedEvent(
                topicId,
                command.language(),
                description,
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicCategoryCommand command) {
        requireManager(command.requester());
        requireCategory(topicId, command.category());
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
        String next = requireUrl(command.imageUrl(), MAX_IMAGE_URL_LENGTH,
                () -> new TopicProblems.TopicImageUrlTooLongProblem(topicId.value(), MAX_IMAGE_URL_LENGTH));
        if (Objects.equals(next, imageUrl)) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicImageUpdatedEvent(
                topicId,
                next,
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicBannerCommand command) {
        requireManager(command.requester());
        String next = requireUrl(command.bannerUrl(), MAX_BANNER_URL_LENGTH,
                () -> new TopicProblems.TopicBannerUrlTooLongProblem(topicId.value(), MAX_BANNER_URL_LENGTH));
        if (Objects.equals(next, bannerUrl)) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicBannerUpdatedEvent(
                topicId,
                next,
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicPictogramCommand command) {
        requireManager(command.requester());
        String next = requireUrl(command.pictogramUrl(), MAX_PICTOGRAM_URL_LENGTH,
                () -> new TopicProblems.TopicPictogramUrlTooLongProblem(topicId.value(), MAX_PICTOGRAM_URL_LENGTH));
        if (Objects.equals(next, pictogramUrl)) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicPictogramUpdatedEvent(
                topicId,
                next,
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicTitlesCommand command) {
        requireManager(command.requester());
        Map<String, String> next = TopicTitles.normalize(topicId, command.titles());
        Map<String, String> current = titles.getOrDefault(command.language(), Map.of());
        if (next.equals(current)) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicTitlesUpdatedEvent(
                topicId,
                command.language(),
                next,
                command.requester().playerId(),
                command.updatedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.UpdateTopicOfficialCommand command) {
        requireStaff(topicId, command.requester());
        if (command.official() == official) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicOfficialUpdatedEvent(
                topicId,
                command.official(),
                command.requester().playerId(),
                command.updatedAt()));
    }

    /**
     * Publie le brouillon : 7 questions jouables, approuvées dans une même langue. Appelée par
     * {@code TopicCommandHandler}, qui les a comptées.
     */
    public void publish(TopicCommand.PublishTopicCommand command, int playableQuestions) {
        requireManager(command.requester());
        requireDraft();
        requireOpen();
        requirePlayable(playableQuestions);
        AggregateLifecycle.apply(new TopicEvent.TopicPublishedEvent(
                topicId,
                command.requester().playerId(),
                command.publishedAt()));
    }

    /** Repasse le sujet publié en brouillon ; sans effet sur un brouillon. Appelée par {@code TopicCommandHandler}. */
    public void unpublish(TopicCommand.UnpublishTopicCommand command, int playableQuestions) {
        requireManager(command.requester());
        if (status != TopicStatus.PUBLISHED) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicUnpublishedEvent(
                topicId,
                creatorId,
                command.reason(),
                playableQuestions,
                command.requester().playerId(),
                command.unpublishedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.CloseTopicCommand command) {
        requireStaff(topicId, command.requester());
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
        requireStaff(topicId, command.requester());
        if (!closed) {
            return;
        }
        AggregateLifecycle.apply(new TopicEvent.TopicReopenedEvent(
                topicId,
                command.requester().playerId(),
                command.reopenedAt()));
    }

    @CommandHandler
    public void handle(TopicCommand.DeleteTopicCommand command) {
        requireCreator(command.requester());
        requireDraft();
        AggregateLifecycle.apply(new TopicEvent.TopicDeletedEvent(
                topicId,
                command.requester().playerId(),
                command.deletedAt()));
    }

    /** Idempotente : un membre déjà dans l'équipe n'est pas ajouté de nouveau, son rôle se change à part. */
    @CommandHandler
    public void handle(TopicCommand.AddTopicMemberCommand command) {
        TopicPermissions permissions = requireManager(command.requester());
        requireMembersAddable(permissions);
        requireAssignableRole(command.requester(), command.memberId(), command.role(), command.memberPremium());
        if (members.containsKey(command.memberId())) {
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
        TopicMemberEntity member = requireMember(command.memberId());
        requireAssignableRole(command.requester(), command.memberId(), command.role(), command.memberPremium());
        if (member.has(command.role())) {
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
        requireNotCreator(command.requester(), command.memberId());
        if (!members.containsKey(command.memberId())) {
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
        creatorId = event.creatorId();
        names.putAll(event.names());
        descriptions.putAll(event.descriptions());
        category = event.category();
        imageUrl = event.imageUrl();
        pictogramUrl = event.pictogramUrl();
        titles.putAll(event.titles());
        official = event.official();
        status = TopicStatus.DRAFT;
        members.put(creatorId, new TopicMemberEntity(creatorId, TopicTeamRole.CREATOR));
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicNameUpdatedEvent event) {
        names.put(event.language(), event.name());
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicDescriptionUpdatedEvent event) {
        if (event.description() == null) {
            descriptions.remove(event.language());
        } else {
            descriptions.put(event.language(), event.description());
        }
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
        if (event.titles().isEmpty()) {
            titles.remove(event.language());
        } else {
            titles.put(event.language(), event.titles());
        }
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
        members.put(event.memberId(), new TopicMemberEntity(event.memberId(), event.role()));
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicMemberRoleUpdatedEvent event) {
        members.get(event.memberId()).updateRole(event.role());
    }

    @EventSourcingHandler
    void on(TopicEvent.TopicMemberRemovedEvent event) {
        members.remove(event.memberId());
    }

    private TopicPermissions requireManager(Requester requester) {
        TopicPermissions permissions = requester.permissions(roleOf(requester.playerId()));
        if (!permissions.canManage()) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
        }
        return permissions;
    }

    private void requireMembersAddable(TopicPermissions permissions) {
        if (!permissions.canAddMembers()) {
            throw new TopicProblems.TopicPremiumRequiredProblem(topicId.value());
        }
    }

    private void requireCreator(Requester requester) {
        if (!requester.staff() && !creatorId.equals(requester.playerId())) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
        }
    }

    private void requireNotCreator(Requester requester, PlayerIdentifier memberId) {
        if (creatorId.equals(memberId)) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
        }
    }

    /** Le rôle donné n'est jamais celui de créateur, jamais au créateur ; un administrateur doit être Premium. */
    private void requireAssignableRole(Requester requester, PlayerIdentifier memberId, TopicTeamRole role,
                                       boolean memberPremium) {
        requireNotCreator(requester, memberId);
        if (role == null || role == TopicTeamRole.CREATOR) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
        }
        if (role == TopicTeamRole.ADMIN && !memberPremium) {
            throw new TopicProblems.TopicPremiumRequiredProblem(topicId.value());
        }
    }

    private TopicMemberEntity requireMember(PlayerIdentifier memberId) {
        TopicMemberEntity member = members.get(memberId);
        if (member == null) {
            throw new TopicProblems.TopicMemberNotFoundProblem(topicId.value(), memberId.value());
        }
        return member;
    }

    private void requireDraft() {
        if (status != TopicStatus.DRAFT) {
            throw new TopicProblems.TopicNotInDraftProblem(topicId.value());
        }
    }

    private void requireOpen() {
        if (closed) {
            throw new TopicProblems.TopicClosedProblem(topicId.value());
        }
    }

    private void requirePlayable(int playableQuestions) {
        if (playableQuestions < MIN_QUESTIONS_TO_PUBLISH) {
            throw new QuestionProblems.NotEnoughApprovedQuestionsProblem(
                    topicId.value(),
                    playableQuestions,
                    MIN_QUESTIONS_TO_PUBLISH);
        }
    }

    private @Nullable TopicTeamRole roleOf(PlayerIdentifier playerId) {
        TopicMemberEntity member = members.get(playerId);
        if (member == null) {
            return null;
        }
        return member.role();
    }

    private static void requireStaff(TopicIdentifier topicId, Requester requester) {
        if (!requester.staff()) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
        }
    }

    private static Map<Language, String> requireNames(TopicIdentifier topicId, Map<Language, String> names) {
        if (names == null || !names.containsKey(Language.FR)) {
            throw new TopicProblems.TopicNameEmptyProblem(topicId.value());
        }
        Map<Language, String> clean = new EnumMap<>(Language.class);
        for (Map.Entry<Language, String> entry : names.entrySet()) {
            clean.put(entry.getKey(), requireName(topicId, entry.getValue()));
        }
        return clean;
    }

    private static String requireName(TopicIdentifier topicId, String name) {
        if (name == null || name.isBlank()) {
            throw new TopicProblems.TopicNameEmptyProblem(topicId.value());
        }
        String value = name.trim();
        if (value.length() > MAX_NAME_LENGTH) {
            throw new TopicProblems.TopicNameTooLongProblem(topicId.value(), MAX_NAME_LENGTH);
        }
        return value;
    }

    private static Map<Language, String> requireDescriptions(TopicIdentifier topicId,
                                                             Map<Language, String> descriptions) {
        Map<Language, String> clean = new EnumMap<>(Language.class);
        if (descriptions == null) {
            return clean;
        }
        for (Map.Entry<Language, String> entry : descriptions.entrySet()) {
            String description = requireDescription(topicId, entry.getValue());
            if (description != null) {
                clean.put(entry.getKey(), description);
            }
        }
        return clean;
    }

    /** Une description vide s'efface ({@code null}). */
    private static @Nullable String requireDescription(TopicIdentifier topicId, @Nullable String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        String value = description.trim();
        if (value.length() > MAX_DESCRIPTION_LENGTH) {
            throw new TopicProblems.TopicDescriptionTooLongProblem(topicId.value(), MAX_DESCRIPTION_LENGTH);
        }
        return value;
    }

    private static void requireCategory(TopicIdentifier topicId, TopicCategory category) {
        if (category == null) {
            throw new TopicProblems.TopicCategoryEmptyProblem(topicId.value());
        }
    }

    /** Une URL vide s'efface ({@code null}). */
    private static @Nullable String requireUrl(@Nullable String url, int maxLength,
                                               Supplier<RuntimeException> tooLong) {
        if (url == null || url.isBlank()) {
            return null;
        }
        if (url.length() > maxLength) {
            throw tooLong.get();
        }
        return url;
    }

    private static Map<Language, Map<String, String>> requireTitles(TopicIdentifier topicId,
                                                                   Map<Language, Map<String, String>> titles) {
        Map<Language, Map<String, String>> clean = new LinkedHashMap<>();
        if (titles == null) {
            return clean;
        }
        for (Map.Entry<Language, Map<String, String>> entry : titles.entrySet()) {
            Map<String, String> labels = TopicTitles.normalize(topicId, entry.getValue());
            if (!labels.isEmpty()) {
                clean.put(entry.getKey(), labels);
            }
        }
        return clean;
    }
}
