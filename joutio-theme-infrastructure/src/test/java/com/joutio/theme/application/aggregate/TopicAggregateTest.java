package com.joutio.theme.application.aggregate;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.application.port.out.PlayableQuestionsPort;
import com.joutio.theme.application.port.out.CreationQuotaPort;
import com.joutio.theme.application.port.out.RequesterRightsPort;
import com.joutio.theme.domain.command.TopicCommand;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.PlayerPlan;
import com.joutio.theme.domain.model.CreatorQuota;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.PlayableQuestions;
import com.joutio.theme.domain.model.RequesterRights;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDescription;
import com.joutio.theme.domain.model.TopicDescriptions;
import com.joutio.theme.domain.model.TopicName;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicTierTitles;
import com.joutio.theme.domain.model.TopicTitle;
import com.joutio.theme.domain.model.TopicTitleTier;
import com.joutio.theme.domain.model.TopicTitles;
import com.joutio.theme.domain.model.TopicUnpublishReason;
import com.joutio.theme.domain.model.TopicQuota;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

class TopicAggregateTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");
    private static final PlayerIdentifier CREATOR = new PlayerIdentifier("creator");
    private static final PlayerIdentifier MEMBER = new PlayerIdentifier("member");
    private static final PlayerIdentifier STRANGER = new PlayerIdentifier("stranger");
    private static final TopicNames NAMES = new TopicNames(Map.of(Language.FR, new TopicName("Histoire")));
    private static final ModerationNote DMCA = new ModerationNote("DMCA");

    private final AggregateTestFixture<TopicAggregate> fixture = new AggregateTestFixture<>(TopicAggregate.class);

    private int playableQuestions;
    private final Map<PlayerIdentifier, PlayerPlan> plans = new HashMap<>();
    private final Set<PlayerIdentifier> staffs = new HashSet<>();
    private long creatorPublishedTopics;
    private long countedQuestions;

    private void playable(int questions) {
        playableQuestions = questions;
    }

    @BeforeEach
    void setUp() {
        playable(7);
        PlayableQuestionsPort playableQuestionsPort = topicId -> new PlayableQuestions(playableQuestions);
        fixture.registerInjectableResource(playableQuestionsPort);
        fixture.registerInjectableResource((RequesterRightsPort) this::rightsOf);
        fixture.registerInjectableResource(new CreationQuotaPort() {
            @Override
            public TopicQuota quotaOf(TopicIdentifier topicId, PlayerIdentifier creatorId, TopicStatus status) {
                CreatorQuota creator = new CreatorQuota(creatorId, planOf(creatorId), creatorPublishedTopics);
                return new TopicQuota(topicId, creator, status, countedQuestions);
            }

            @Override
            public TopicQuota quotaOf(TopicIdentifier topicId) {
                throw new UnsupportedOperationException("Le sujet lit son quota avec son propre état");
            }
        });
    }

    @Test
    void create_recordsTheDraftAndItsCreator() {
        fixture.givenCurrentTime(NOW)
                .when(create(false, CREATOR))
                .expectEvents(created(false));
    }

    @Test
    void create_official_byStaff_recordsTheOfficialDraft() {
        fixture.givenCurrentTime(NOW)
                .when(create(true, asStaff(CREATOR)))
                .expectEvents(created(true));
    }

    @Test
    void create_official_byAPlayer_isRejected() {
        premium(CREATOR);
        fixture.givenCurrentTime(NOW)
                .when(create(true, CREATOR))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void updateName_recordsTheLanguageName() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.UpdateTopicNameCommand(TOPIC, CREATOR, Language.EN, new TopicName("History")))
                .expectEvents(new TopicEvent.TopicNameUpdatedEvent(TOPIC, Language.EN, new TopicName("History"), CREATOR,
                        NOW));
    }

    @Test
    void updateName_unchanged_isANoOp() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.UpdateTopicNameCommand(TOPIC, CREATOR, Language.FR, new TopicName("Histoire")))
                .expectNoEvents();
    }

    @Test
    void updateName_byAStranger_isRejected() {
        premium(STRANGER);
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.UpdateTopicNameCommand(TOPIC, STRANGER, Language.FR,
                        new TopicName("Autre")))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void updateDescription_none_clearsIt() {
        fixture.givenCurrentTime(NOW).andGiven(created(), new TopicEvent.TopicDescriptionUpdatedEvent(TOPIC, Language.FR,
                        new TopicDescription("Texte"), CREATOR, NOW))
                .when(new TopicCommand.UpdateTopicDescriptionCommand(TOPIC, CREATOR, Language.FR, null))
                .expectEvents(new TopicEvent.TopicDescriptionUpdatedEvent(TOPIC, Language.FR, null, CREATOR, NOW));
    }

    @Test
    void updateBanner_recordsTheBanner() {
        MediaUrl banner = new MediaUrl("https://media.joutio.com/histoire.webp");
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.UpdateTopicBannerCommand(TOPIC, CREATOR, banner))
                .expectEvents(new TopicEvent.TopicBannerUpdatedEvent(TOPIC, banner, CREATOR, NOW));
    }

    @Test
    void updateTitles_recordsTheTitles() {
        TopicTierTitles titles = new TopicTierTitles(Map.of(TopicTitleTier.OR, new TopicTitle("Maréchal")));
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.UpdateTopicTitlesCommand(TOPIC, CREATOR, Language.FR, titles))
                .expectEvents(new TopicEvent.TopicTitlesUpdatedEvent(TOPIC, Language.FR, titles, CREATOR, NOW));
    }

    @Test
    void updateTitles_unchanged_isANoOp() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.UpdateTopicTitlesCommand(TOPIC, CREATOR, Language.FR,
                        TopicTierTitles.NONE))
                .expectNoEvents();
    }

    @Test
    void updateOfficial_byStaff_recordsTheBadge() {
        PlayerIdentifier staff = asStaff(STRANGER);
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.UpdateTopicOfficialCommand(TOPIC, staff, true))
                .expectEvents(new TopicEvent.TopicOfficialUpdatedEvent(TOPIC, true, STRANGER, NOW));
    }

    @Test
    void publish_withSevenPlayableQuestions_publishes() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.PublishTopicCommand(TOPIC, CREATOR))
                .expectEvents(new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW));
    }

    @Test
    void publish_whenTheFreeCreatorAlreadyHasAPublishedTopic_isRejected() {
        creatorPublishedTopics = 1;
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.PublishTopicCommand(TOPIC, CREATOR))
                .expectException(TopicProblems.TopicQuotaExceededProblem.class);
    }

    @Test
    void publish_whenThePremiumCreatorHasRoomLeft_publishes() {
        premium(CREATOR);
        creatorPublishedTopics = 1;
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.PublishTopicCommand(TOPIC, CREATOR))
                .expectEvents(new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW));
    }

    @Test
    void publish_byStaff_ignoresThePlayerPlan() {
        creatorPublishedTopics = 1;
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.PublishTopicCommand(TOPIC, asStaff(STRANGER)))
                .expectEvents(new TopicEvent.TopicPublishedEvent(TOPIC, STRANGER, NOW));
    }

    @Test
    void publish_aTopicOverItsQuestionLimit_isRejected() {
        countedQuestions = PlayerPlan.FREE.maxQuestionsPerTopic() + 1;
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.PublishTopicCommand(TOPIC, CREATOR))
                .expectException(QuestionProblems.QuestionQuotaExceededProblem.class);
    }

    @Test
    void update_aPublishedTopicOfAFreeCreatorOverTheLimit_isFrozen() {
        creatorPublishedTopics = 2;
        fixture.givenCurrentTime(NOW).andGiven(created(), new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW))
                .when(new TopicCommand.UpdateTopicNameCommand(TOPIC, CREATOR, Language.EN,
                        new TopicName("History")))
                .expectException(TopicProblems.TopicOverQuotaProblem.class);
    }

    @Test
    void update_aPublishedTopicOfAPremiumCreator_isNotFrozen() {
        premium(CREATOR);
        creatorPublishedTopics = 2;
        fixture.givenCurrentTime(NOW).andGiven(created(), new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW))
                .when(new TopicCommand.UpdateTopicNameCommand(TOPIC, CREATOR, Language.EN,
                        new TopicName("History")))
                .expectEvents(new TopicEvent.TopicNameUpdatedEvent(TOPIC, Language.EN, new TopicName("History"),
                        CREATOR, NOW));
    }

    @Test
    void update_aDraftOfAFreeCreatorOverTheLimit_isNotFrozen() {
        creatorPublishedTopics = 2;
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.UpdateTopicNameCommand(TOPIC, CREATOR, Language.EN,
                        new TopicName("History")))
                .expectEvents(new TopicEvent.TopicNameUpdatedEvent(TOPIC, Language.EN, new TopicName("History"),
                        CREATOR, NOW));
    }

    @Test
    void publish_belowSevenPlayableQuestions_isRejected() {
        playable(6);
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.PublishTopicCommand(TOPIC, CREATOR))
                .expectException(QuestionProblems.NotEnoughApprovedQuestionsProblem.class);
    }

    @Test
    void publish_closedTopic_isRejected() {
        fixture.givenCurrentTime(NOW).andGiven(created(), new TopicEvent.TopicClosedEvent(TOPIC, DMCA, STRANGER, NOW))
                .when(new TopicCommand.PublishTopicCommand(TOPIC, CREATOR))
                .expectException(TopicProblems.TopicClosedProblem.class);
    }

    @Test
    void unpublish_publishedTopic_carriesItsCreatorAndPlayableQuestions() {
        fixture.givenCurrentTime(NOW).andGiven(created(), new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW))
                .when(new TopicCommand.UnpublishTopicCommand(TOPIC, PlayerIdentifier.system(),
                        TopicUnpublishReason.ACCOUNT_DELETION))
                .expectEvents(new TopicEvent.TopicUnpublishedEvent(TOPIC, CREATOR,
                        TopicUnpublishReason.ACCOUNT_DELETION, new PlayableQuestions(7), PlayerIdentifier.system(),
                        NOW));
    }

    @Test
    void unpublish_draft_isANoOp() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.UnpublishTopicCommand(TOPIC, CREATOR,
                        TopicUnpublishReason.AUTHOR_REQUEST))
                .expectNoEvents();
    }

    @Test
    void close_twice_isANoOp() {
        fixture.givenCurrentTime(NOW).andGiven(created(), new TopicEvent.TopicClosedEvent(TOPIC, DMCA, STRANGER, NOW))
                .when(new TopicCommand.CloseTopicCommand(TOPIC, asStaff(STRANGER), DMCA))
                .expectNoEvents();
    }

    @Test
    void delete_publishedTopic_isRejected() {
        fixture.givenCurrentTime(NOW).andGiven(created(), new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW))
                .when(new TopicCommand.DeleteTopicCommand(TOPIC, CREATOR))
                .expectException(TopicProblems.TopicNotInDraftProblem.class);
    }

    @Test
    void delete_byAnAdmin_isRejected() {
        premium(MEMBER);
        fixture.givenCurrentTime(NOW).andGiven(created(), new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.ADMIN, CREATOR,
                        NOW))
                .when(new TopicCommand.DeleteTopicCommand(TOPIC, MEMBER))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void addMember_byAPremiumCreator_addsTheMember() {
        premium(CREATOR);
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.AddTopicMemberCommand(TOPIC, CREATOR, MEMBER, TopicTeamRole.WRITER))
                .expectEvents(new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.WRITER, CREATOR, NOW));
    }

    @Test
    void addMember_withoutPremium_isRejected() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.AddTopicMemberCommand(TOPIC, CREATOR, MEMBER, TopicTeamRole.WRITER))
                .expectException(TopicProblems.TopicPremiumRequiredProblem.class);
    }

    @Test
    void addMember_adminWithoutPremium_isRejected() {
        premium(CREATOR);
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.AddTopicMemberCommand(TOPIC, CREATOR, MEMBER, TopicTeamRole.ADMIN))
                .expectException(TopicProblems.TopicPremiumRequiredProblem.class);
    }

    @Test
    void addMember_alreadyMember_isANoOp() {
        premium(CREATOR);
        fixture.givenCurrentTime(NOW).andGiven(created(), new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.WRITER, CREATOR,
                        NOW))
                .when(new TopicCommand.AddTopicMemberCommand(TOPIC, CREATOR, MEMBER, TopicTeamRole.WRITER))
                .expectNoEvents();
    }

    @Test
    void updateMemberRole_recordsTheRole() {
        premium(MEMBER);
        fixture.givenCurrentTime(NOW).andGiven(created(), new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.WRITER, CREATOR,
                        NOW))
                .when(new TopicCommand.UpdateTopicMemberRoleCommand(TOPIC, CREATOR, MEMBER, TopicTeamRole.ADMIN))
                .expectEvents(new TopicEvent.TopicMemberRoleUpdatedEvent(TOPIC, MEMBER, TopicTeamRole.ADMIN, CREATOR,
                        NOW));
    }

    @Test
    void updateMemberRole_unknownMember_isRejected() {
        premium(MEMBER);
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.UpdateTopicMemberRoleCommand(TOPIC, CREATOR, MEMBER, TopicTeamRole.ADMIN))
                .expectException(TopicProblems.TopicMemberNotFoundProblem.class);
    }

    @Test
    void removeMember_creator_isRejected() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.RemoveTopicMemberCommand(TOPIC, PlayerIdentifier.system(), CREATOR))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void removeMember_absent_isANoOp() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new TopicCommand.RemoveTopicMemberCommand(TOPIC, CREATOR, MEMBER))
                .expectNoEvents();
    }

    @Test
    void premiumAdmin_managesTheTopic() {
        premium(MEMBER);
        fixture.givenCurrentTime(NOW).andGiven(created(), new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.ADMIN, CREATOR,
                        NOW))
                .when(new TopicCommand.UpdateTopicCategoryCommand(TOPIC, MEMBER,
                        TopicCategory.SCIENCE))
                .expectEvents(new TopicEvent.TopicCategoryUpdatedEvent(TOPIC, TopicCategory.SCIENCE, MEMBER, NOW));
    }

    @Test
    void adminWithoutPremium_actsAsAWriter() {
        fixture.givenCurrentTime(NOW).andGiven(created(), new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.ADMIN, CREATOR,
                        NOW))
                .when(new TopicCommand.UpdateTopicCategoryCommand(TOPIC, MEMBER,
                        TopicCategory.SCIENCE))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    private void premium(PlayerIdentifier playerId) {
        plans.put(playerId, PlayerPlan.PREMIUM);
    }

    private PlayerPlan planOf(PlayerIdentifier playerId) {
        return plans.getOrDefault(playerId, PlayerPlan.FREE);
    }

    private PlayerIdentifier asStaff(PlayerIdentifier playerId) {
        staffs.add(playerId);
        return playerId;
    }

    private RequesterRights rightsOf(PlayerIdentifier playerId) {
        return RequesterRights.of(playerId, planOf(playerId), staffs.contains(playerId));
    }

    private static TopicCommand.CreateTopicCommand create(boolean official, PlayerIdentifier requester) {
        return new TopicCommand.CreateTopicCommand(
                TOPIC,
                requester,
                NAMES,
                TopicDescriptions.NONE,
                TopicCategory.HISTORY,
                null,
                null,
                TopicTitles.NONE,
                official);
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
