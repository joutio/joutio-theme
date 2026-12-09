package com.joutio.theme.domain.aggregate;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.command.TopicCommand;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.PlayableQuestions;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDescription;
import com.joutio.theme.domain.model.TopicDescriptions;
import com.joutio.theme.domain.model.TopicName;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicTierTitles;
import com.joutio.theme.domain.model.TopicTitle;
import com.joutio.theme.domain.model.TopicTitleTier;
import com.joutio.theme.domain.model.TopicTitles;
import com.joutio.theme.domain.model.TopicUnpublishReason;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.modelling.command.Repository;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

class TopicAggregateTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");
    private static final PlayerIdentifier CREATOR = new PlayerIdentifier("creator");
    private static final PlayerIdentifier MEMBER = new PlayerIdentifier("member");
    private static final PlayerIdentifier STRANGER = new PlayerIdentifier("stranger");
    private static final Requester CREATOR_PREMIUM = Requester.player(CREATOR, true);
    private static final Requester CREATOR_FREE = Requester.player(CREATOR, false);
    private static final TopicNames NAMES = new TopicNames(Map.of(Language.FR, new TopicName("Histoire")));
    private static final ModerationNote DMCA = new ModerationNote("DMCA");

    private final AggregateTestFixture<TopicAggregate> fixture = new AggregateTestFixture<>(TopicAggregate.class);

    /** Ce que fait {@code TopicCommandHandler} : il compte les questions jouables avant d'appeler l'agrégat. */
    static final class PlayableQuestionsHandler {

        private final Repository<TopicAggregate> topics;
        private final PlayableQuestions playable;

        PlayableQuestionsHandler(Repository<TopicAggregate> topics, PlayableQuestions playable) {
            this.topics = topics;
            this.playable = playable;
        }

        @CommandHandler
        void handle(TopicCommand.PublishTopicCommand command) {
            topics.load(command.topicId().value()).execute(topic -> topic.publish(command, playable));
        }

        @CommandHandler
        void handle(TopicCommand.UnpublishTopicCommand command) {
            topics.load(command.topicId().value()).execute(topic -> topic.unpublish(command, playable));
        }
    }

    private void playable(int questions) {
        fixture.registerAnnotatedCommandHandler(
                new PlayableQuestionsHandler(fixture.getRepository(), new PlayableQuestions(questions)));
    }

    @BeforeEach
    void defaultPlayable() {
        playable(7);
    }

    @Test
    void create_recordsTheDraftAndItsCreator() {
        fixture.givenNoPriorActivity()
                .when(create(false, CREATOR_FREE))
                .expectEvents(created(false));
    }

    @Test
    void create_official_byAPlayer_isRejected() {
        fixture.givenNoPriorActivity()
                .when(create(true, CREATOR_PREMIUM))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void updateName_recordsTheLanguageName() {
        fixture.given(created())
                .when(new TopicCommand.UpdateTopicNameCommand(TOPIC, CREATOR_FREE, Language.EN, new TopicName("History"),
                        NOW))
                .expectEvents(new TopicEvent.TopicNameUpdatedEvent(TOPIC, Language.EN, new TopicName("History"), CREATOR,
                        NOW));
    }

    @Test
    void updateName_unchanged_isANoOp() {
        fixture.given(created())
                .when(new TopicCommand.UpdateTopicNameCommand(TOPIC, CREATOR_FREE, Language.FR, new TopicName("Histoire"),
                        NOW))
                .expectNoEvents();
    }

    @Test
    void updateName_byAStranger_isRejected() {
        fixture.given(created())
                .when(new TopicCommand.UpdateTopicNameCommand(TOPIC, Requester.player(STRANGER, true), Language.FR,
                        new TopicName("Autre"), NOW))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void updateDescription_none_clearsIt() {
        fixture.given(created(), new TopicEvent.TopicDescriptionUpdatedEvent(TOPIC, Language.FR,
                        new TopicDescription("Texte"), CREATOR, NOW))
                .when(new TopicCommand.UpdateTopicDescriptionCommand(TOPIC, CREATOR_FREE, Language.FR, null, NOW))
                .expectEvents(new TopicEvent.TopicDescriptionUpdatedEvent(TOPIC, Language.FR, null, CREATOR, NOW));
    }

    @Test
    void updateImage_recordsTheImage() {
        MediaUrl image = new MediaUrl("https://media.joutio.com/histoire.webp");
        fixture.given(created())
                .when(new TopicCommand.UpdateTopicImageCommand(TOPIC, CREATOR_FREE, image, NOW))
                .expectEvents(new TopicEvent.TopicImageUpdatedEvent(TOPIC, image, CREATOR, NOW));
    }

    @Test
    void updateTitles_recordsTheTitles() {
        TopicTierTitles titles = new TopicTierTitles(Map.of(TopicTitleTier.OR, new TopicTitle("Maréchal")));
        fixture.given(created())
                .when(new TopicCommand.UpdateTopicTitlesCommand(TOPIC, CREATOR_FREE, Language.FR, titles, NOW))
                .expectEvents(new TopicEvent.TopicTitlesUpdatedEvent(TOPIC, Language.FR, titles, CREATOR, NOW));
    }

    @Test
    void updateTitles_unchanged_isANoOp() {
        fixture.given(created())
                .when(new TopicCommand.UpdateTopicTitlesCommand(TOPIC, CREATOR_FREE, Language.FR,
                        TopicTierTitles.NONE, NOW))
                .expectNoEvents();
    }

    @Test
    void updateOfficial_byStaff_recordsTheBadge() {
        Requester staff = Requester.staff(STRANGER);
        fixture.given(created())
                .when(new TopicCommand.UpdateTopicOfficialCommand(TOPIC, staff, true, NOW))
                .expectEvents(new TopicEvent.TopicOfficialUpdatedEvent(TOPIC, true, STRANGER, NOW));
    }

    @Test
    void publish_withSevenPlayableQuestions_publishes() {
        fixture.given(created())
                .when(new TopicCommand.PublishTopicCommand(TOPIC, CREATOR_FREE, NOW))
                .expectEvents(new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW));
    }

    @Test
    void publish_belowSevenPlayableQuestions_isRejected() {
        playable(6);
        fixture.given(created())
                .when(new TopicCommand.PublishTopicCommand(TOPIC, CREATOR_FREE, NOW))
                .expectException(QuestionProblems.NotEnoughApprovedQuestionsProblem.class);
    }

    @Test
    void publish_closedTopic_isRejected() {
        fixture.given(created(), new TopicEvent.TopicClosedEvent(TOPIC, DMCA, STRANGER, NOW))
                .when(new TopicCommand.PublishTopicCommand(TOPIC, CREATOR_FREE, NOW))
                .expectException(TopicProblems.TopicClosedProblem.class);
    }

    @Test
    void unpublish_publishedTopic_carriesItsCreatorAndPlayableQuestions() {
        fixture.given(created(), new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW))
                .when(new TopicCommand.UnpublishTopicCommand(TOPIC, Requester.system(),
                        TopicUnpublishReason.ACCOUNT_DELETION, NOW))
                .expectEvents(new TopicEvent.TopicUnpublishedEvent(TOPIC, CREATOR,
                        TopicUnpublishReason.ACCOUNT_DELETION, new PlayableQuestions(7), Requester.system().playerId(),
                        NOW));
    }

    @Test
    void unpublish_draft_isANoOp() {
        fixture.given(created())
                .when(new TopicCommand.UnpublishTopicCommand(TOPIC, CREATOR_FREE,
                        TopicUnpublishReason.AUTHOR_REQUEST, NOW))
                .expectNoEvents();
    }

    @Test
    void close_twice_isANoOp() {
        fixture.given(created(), new TopicEvent.TopicClosedEvent(TOPIC, DMCA, STRANGER, NOW))
                .when(new TopicCommand.CloseTopicCommand(TOPIC, Requester.staff(STRANGER), DMCA, NOW))
                .expectNoEvents();
    }

    @Test
    void delete_publishedTopic_isRejected() {
        fixture.given(created(), new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW))
                .when(new TopicCommand.DeleteTopicCommand(TOPIC, CREATOR_FREE, NOW))
                .expectException(TopicProblems.TopicNotInDraftProblem.class);
    }

    @Test
    void delete_byAnAdmin_isRejected() {
        fixture.given(created(), new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.ADMIN, CREATOR,
                        NOW))
                .when(new TopicCommand.DeleteTopicCommand(TOPIC, Requester.player(MEMBER, true), NOW))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void addMember_byAPremiumCreator_addsTheMember() {
        fixture.given(created())
                .when(new TopicCommand.AddTopicMemberCommand(TOPIC, CREATOR_PREMIUM, MEMBER, TopicTeamRole.WRITER,
                        false, NOW))
                .expectEvents(new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.WRITER, CREATOR, NOW));
    }

    @Test
    void addMember_withoutPremium_isRejected() {
        fixture.given(created())
                .when(new TopicCommand.AddTopicMemberCommand(TOPIC, CREATOR_FREE, MEMBER, TopicTeamRole.WRITER,
                        false, NOW))
                .expectException(TopicProblems.TopicPremiumRequiredProblem.class);
    }

    @Test
    void addMember_adminWithoutPremium_isRejected() {
        fixture.given(created())
                .when(new TopicCommand.AddTopicMemberCommand(TOPIC, CREATOR_PREMIUM, MEMBER, TopicTeamRole.ADMIN,
                        false, NOW))
                .expectException(TopicProblems.TopicPremiumRequiredProblem.class);
    }

    @Test
    void addMember_alreadyMember_isANoOp() {
        fixture.given(created(), new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.WRITER, CREATOR,
                        NOW))
                .when(new TopicCommand.AddTopicMemberCommand(TOPIC, CREATOR_PREMIUM, MEMBER, TopicTeamRole.WRITER,
                        false, NOW))
                .expectNoEvents();
    }

    @Test
    void updateMemberRole_recordsTheRole() {
        fixture.given(created(), new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.WRITER, CREATOR,
                        NOW))
                .when(new TopicCommand.UpdateTopicMemberRoleCommand(TOPIC, CREATOR_FREE, MEMBER, TopicTeamRole.ADMIN,
                        true, NOW))
                .expectEvents(new TopicEvent.TopicMemberRoleUpdatedEvent(TOPIC, MEMBER, TopicTeamRole.ADMIN, CREATOR,
                        NOW));
    }

    @Test
    void updateMemberRole_unknownMember_isRejected() {
        fixture.given(created())
                .when(new TopicCommand.UpdateTopicMemberRoleCommand(TOPIC, CREATOR_FREE, MEMBER, TopicTeamRole.ADMIN,
                        true, NOW))
                .expectException(TopicProblems.TopicMemberNotFoundProblem.class);
    }

    @Test
    void removeMember_creator_isRejected() {
        fixture.given(created())
                .when(new TopicCommand.RemoveTopicMemberCommand(TOPIC, Requester.system(), CREATOR, NOW))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void removeMember_absent_isANoOp() {
        fixture.given(created())
                .when(new TopicCommand.RemoveTopicMemberCommand(TOPIC, CREATOR_FREE, MEMBER, NOW))
                .expectNoEvents();
    }

    @Test
    void premiumAdmin_managesTheTopic() {
        fixture.given(created(), new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.ADMIN, CREATOR,
                        NOW))
                .when(new TopicCommand.UpdateTopicCategoryCommand(TOPIC, Requester.player(MEMBER, true),
                        TopicCategory.SCIENCE, NOW))
                .expectEvents(new TopicEvent.TopicCategoryUpdatedEvent(TOPIC, TopicCategory.SCIENCE, MEMBER, NOW));
    }

    @Test
    void adminWithoutPremium_actsAsAWriter() {
        fixture.given(created(), new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.ADMIN, CREATOR,
                        NOW))
                .when(new TopicCommand.UpdateTopicCategoryCommand(TOPIC, Requester.player(MEMBER, false),
                        TopicCategory.SCIENCE, NOW))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    private static TopicCommand.CreateTopicCommand create(boolean official, Requester requester) {
        return new TopicCommand.CreateTopicCommand(
                TOPIC,
                requester,
                NAMES,
                TopicDescriptions.NONE,
                TopicCategory.HISTORY,
                null,
                null,
                TopicTitles.NONE,
                official,
                NOW);
    }

    private static TopicEvent.TopicCreatedEvent created() {
        return created(false);
    }

    private static TopicEvent.TopicCreatedEvent created(boolean official) {
        return new TopicEvent.TopicCreatedEvent(
                TOPIC,
                CREATOR,
                NAMES,
                TopicDescriptions.NONE,
                TopicCategory.HISTORY,
                null,
                null,
                TopicTitles.NONE,
                official,
                NOW);
    }
}
