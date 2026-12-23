package com.joutio.theme.application.aggregate;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.application.port.out.RequesterRightsPort;
import com.joutio.theme.application.port.out.TopicTeamPort;
import com.joutio.theme.application.port.out.CreationQuotaPort;
import com.joutio.theme.domain.command.QuestionCommand;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.PlayerPlan;
import com.joutio.theme.domain.model.CreatorQuota;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.QuestionAnswers;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import com.joutio.theme.domain.model.QuestionText;
import com.joutio.theme.domain.model.RequesterRights;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicQuota;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

class QuestionAggregateTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final QuestionIdentifier QUESTION = new QuestionIdentifier("question-1");
    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");
    private static final PlayerIdentifier AUTHOR = new PlayerIdentifier("author");
    private static final PlayerIdentifier MANAGER = new PlayerIdentifier("manager");
    private static final QuestionContent FRENCH = content(Language.FR, "Capitale de la France ?");
    private static final QuestionContents CONTENTS = QuestionContents.of(List.of(FRENCH));
    private static final ModerationNote NOTE = new ModerationNote("3 signalements");
    private static final ModerationNote OK = new ModerationNote("ok");

    private final AggregateTestFixture<QuestionAggregate> fixture =
            new AggregateTestFixture<>(QuestionAggregate.class);

    QuestionAggregateTest() {
        Map<PlayerIdentifier, TopicTeamRole> roles = Map.of(
                AUTHOR, TopicTeamRole.WRITER,
                MANAGER, TopicTeamRole.CREATOR);
        TopicTeamPort team = (topicId, playerId) -> roles.get(playerId);
        fixture.registerInjectableResource(team);
        fixture.registerInjectableResource((RequesterRightsPort) this::rightsOf);
        fixture.registerInjectableResource(new CreationQuotaPort() {
            @Override
            public TopicQuota quotaOf(TopicIdentifier topicId, PlayerIdentifier creatorId, TopicStatus status) {
                throw new UnsupportedOperationException("Une question lit le quota de son sujet en entier");
            }

            @Override
            public TopicQuota quotaOf(TopicIdentifier topicId) {
                CreatorQuota creator = new CreatorQuota(MANAGER, planOf(MANAGER), creatorPublishedTopics);
                return new TopicQuota(topicId, creator, topicStatus, countedQuestions);
            }
        });
    }

    private TopicStatus topicStatus = TopicStatus.DRAFT;
    private final Map<PlayerIdentifier, PlayerPlan> plans = new HashMap<>();
    private final Set<PlayerIdentifier> staffs = new HashSet<>();
    private long creatorPublishedTopics;
    private long countedQuestions;

    @Test
    void create_inATopicAtItsQuestionLimit_isRejected() {
        countedQuestions = PlayerPlan.FREE.maxQuestionsPerTopic();
        fixture.givenCurrentTime(NOW)
                .when(create(AUTHOR))
                .expectException(QuestionProblems.QuestionQuotaExceededProblem.class);
    }

    @Test
    void create_inATopicOfAPremiumCreator_hasMoreRoom() {
        premium(MANAGER);
        countedQuestions = PlayerPlan.FREE.maxQuestionsPerTopic();
        fixture.givenCurrentTime(NOW)
                .when(create(AUTHOR))
                .expectEvents(created());
    }

    @Test
    void updateContent_ofAFrozenTopic_isRejected() {
        topicStatus = TopicStatus.PUBLISHED;
        creatorPublishedTopics = 2;
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new QuestionCommand.UpdateQuestionContentCommand(QUESTION, AUTHOR,
                        content(Language.EN, "Capital of France?")))
                .expectException(TopicProblems.TopicOverQuotaProblem.class);
    }

    @Test
    void resubmit_inATopicAtItsQuestionLimit_isRejected() {
        countedQuestions = PlayerPlan.FREE.maxQuestionsPerTopic();
        fixture.givenCurrentTime(NOW).andGiven(created(), new QuestionEvent.QuestionRejectedEvent(QUESTION, TOPIC, NOTE, MANAGER, NOW))
                .when(new QuestionCommand.ResubmitQuestionCommand(QUESTION, AUTHOR))
                .expectException(QuestionProblems.QuestionQuotaExceededProblem.class);
    }

    @Test
    void create_byStaff_ignoresTheQuestionLimit() {
        countedQuestions = PlayerPlan.FREE.maxQuestionsPerTopic();
        fixture.givenCurrentTime(NOW)
                .when(new QuestionCommand.CreateQuestionCommand(QUESTION, asStaff(MANAGER),
                        TOPIC, CONTENTS, QuestionChoice.A, null))
                .expectEvents(new QuestionEvent.QuestionCreatedEvent(QUESTION, TOPIC, CONTENTS, QuestionChoice.A,
                        null, MANAGER, NOW));
    }

    @Test
    void create_byAWriter_addsAPendingQuestion() {
        fixture.givenCurrentTime(NOW)
                .when(create(AUTHOR))
                .expectEvents(created());
    }

    @Test
    void create_byAStranger_isRejected() {
        fixture.givenCurrentTime(NOW)
                .when(create(new PlayerIdentifier("stranger")))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void updateContent_newLanguage_isAdded() {
        QuestionContent english = content(Language.EN, "Capital of France?");
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new QuestionCommand.UpdateQuestionContentCommand(QUESTION, AUTHOR, english))
                .expectEvents(new QuestionEvent.QuestionContentUpdatedEvent(QUESTION, TOPIC, english, AUTHOR, NOW));
    }

    @Test
    void updateContent_unchanged_isANoOp() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new QuestionCommand.UpdateQuestionContentCommand(QUESTION, AUTHOR, FRENCH))
                .expectNoEvents();
    }

    @Test
    void updateContent_ofAnApprovedQuestion_byItsWriter_isRejected() {
        fixture.givenCurrentTime(NOW).andGiven(created(), approved())
                .when(new QuestionCommand.UpdateQuestionContentCommand(QUESTION, AUTHOR,
                        content(Language.FR, "Autre ?")))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void updateCorrectAnswer_recordsTheAnswer() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new QuestionCommand.UpdateQuestionCorrectAnswerCommand(QUESTION, MANAGER,
                        QuestionChoice.B))
                .expectEvents(new QuestionEvent.QuestionCorrectAnswerUpdatedEvent(QUESTION, TOPIC, QuestionChoice.B,
                        MANAGER, NOW));
    }

    @Test
    void approve_byAManager_approves() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new QuestionCommand.ApproveQuestionCommand(QUESTION, MANAGER))
                .expectEvents(approved());
    }

    @Test
    void approve_byAWriter_isRejected() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new QuestionCommand.ApproveQuestionCommand(QUESTION, AUTHOR))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void approve_twice_isRejected() {
        fixture.givenCurrentTime(NOW).andGiven(created(), approved())
                .when(new QuestionCommand.ApproveQuestionCommand(QUESTION, MANAGER))
                .expectException(QuestionProblems.QuestionAlreadyApprovedProblem.class);
    }

    @Test
    void suspend_approvedQuestion_bySystem_suspends() {
        fixture.givenCurrentTime(NOW).andGiven(created(), approved())
                .when(suspend(NOW))
                .expectEvents(new QuestionEvent.QuestionSuspendedEvent(QUESTION, TOPIC,
                        QuestionSuspensionReason.AUTO_REPORT_THRESHOLD, NOTE, PlayerIdentifier.system(),
                        NOW));
    }

    @Test
    void suspend_pendingQuestion_isANoOp() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(suspend(NOW))
                .expectNoEvents();
    }

    @Test
    void suspend_forAReportBeforeTheLastReinstatement_isANoOp() {
        Instant reinstatedAt = NOW.plusSeconds(60);
        fixture.givenCurrentTime(NOW).andGiven(created(), approved(), suspended(),
                        new QuestionEvent.QuestionReinstatedEvent(QUESTION, TOPIC, null, MANAGER, reinstatedAt))
                .when(suspend(NOW))
                .expectNoEvents();
    }

    @Test
    void reinstate_suspendedQuestion_approvesItAgain() {
        fixture.givenCurrentTime(NOW).andGiven(created(), approved(), suspended())
                .when(new QuestionCommand.ReinstateQuestionCommand(QUESTION, MANAGER, OK))
                .expectEvents(new QuestionEvent.QuestionReinstatedEvent(QUESTION, TOPIC, OK, MANAGER, NOW));
    }

    @Test
    void archive_byAManager_archives() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new QuestionCommand.ArchiveQuestionCommand(QUESTION, MANAGER, OK))
                .expectEvents(new QuestionEvent.QuestionArchivedEvent(QUESTION, TOPIC, OK, MANAGER, NOW));
    }

    @Test
    void delete_byItsWriter_whilePending_deletes() {
        fixture.givenCurrentTime(NOW).andGiven(created())
                .when(new QuestionCommand.DeleteQuestionCommand(QUESTION, AUTHOR))
                .expectEvents(new QuestionEvent.QuestionDeletedEvent(QUESTION, TOPIC, AUTHOR, NOW));
    }

    @Test
    void updateDifficulty_unchanged_isANoOp() {
        fixture.givenCurrentTime(NOW).andGiven(created(), new QuestionEvent.QuestionDifficultyUpdatedEvent(QUESTION, TOPIC,
                        QuestionDifficulty.EASY, NOW))
                .when(new QuestionCommand.UpdateQuestionDifficultyCommand(QUESTION, QuestionDifficulty.EASY))
                .expectNoEvents();
    }

    private static QuestionCommand.CreateQuestionCommand create(PlayerIdentifier requester) {
        return new QuestionCommand.CreateQuestionCommand(QUESTION, requester, TOPIC, CONTENTS,
                QuestionChoice.A, null);
    }

    private static QuestionCommand.SuspendQuestionCommand suspend(Instant reportedAt) {
        return new QuestionCommand.SuspendQuestionCommand(QUESTION, PlayerIdentifier.system(),
                QuestionSuspensionReason.AUTO_REPORT_THRESHOLD, NOTE, reportedAt);
    }

    private static QuestionEvent.QuestionCreatedEvent created() {
        return new QuestionEvent.QuestionCreatedEvent(QUESTION, TOPIC, CONTENTS, QuestionChoice.A,
                null, AUTHOR, NOW);
    }

    private static QuestionEvent.QuestionApprovedEvent approved() {
        return new QuestionEvent.QuestionApprovedEvent(QUESTION, TOPIC, MANAGER, NOW);
    }

    private static QuestionEvent.QuestionSuspendedEvent suspended() {
        return new QuestionEvent.QuestionSuspendedEvent(QUESTION, TOPIC,
                QuestionSuspensionReason.AUTO_REPORT_THRESHOLD, null, PlayerIdentifier.system(), NOW);
    }

    private static QuestionContent content(Language language, String text) {
        QuestionAnswers answers = new QuestionAnswers(Map.of(
                QuestionChoice.A, "Paris",
                QuestionChoice.B, "Lyon",
                QuestionChoice.C, "Lille",
                QuestionChoice.D, "Nice"));
        return new QuestionContent(language, new QuestionText(text), answers, null);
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
}
