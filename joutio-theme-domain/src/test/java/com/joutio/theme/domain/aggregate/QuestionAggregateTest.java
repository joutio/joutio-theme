package com.joutio.theme.domain.aggregate;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.command.QuestionCommand;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.QuestionAnswers;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import com.joutio.theme.domain.model.QuestionText;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.modelling.command.Repository;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

class QuestionAggregateTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final QuestionIdentifier QUESTION = new QuestionIdentifier("question-1");
    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");
    private static final PlayerIdentifier AUTHOR = new PlayerIdentifier("author");
    private static final PlayerIdentifier MANAGER = new PlayerIdentifier("manager");
    private static final Requester AUTHOR_PLAYER = Requester.player(AUTHOR, false);
    private static final Requester MANAGER_PLAYER = Requester.player(MANAGER, false);
    private static final QuestionContent FRENCH = content(Language.FR, "Capitale de la France ?");
    private static final QuestionContents CONTENTS = QuestionContents.of(List.of(FRENCH));
    private static final ModerationNote NOTE = new ModerationNote("3 signalements");
    private static final ModerationNote OK = new ModerationNote("ok");

    private final AggregateTestFixture<QuestionAggregate> fixture =
            new AggregateTestFixture<>(QuestionAggregate.class);

    /** Ce que fait {@code QuestionCommandHandler} : il lit le rôle du demandeur et le donne à l'agrégat. */
    static final class TeamRoles {

        private final Repository<QuestionAggregate> questions;
        private final Map<PlayerIdentifier, TopicTeamRole> roles;

        TeamRoles(Repository<QuestionAggregate> questions, Map<PlayerIdentifier, TopicTeamRole> roles) {
            this.questions = questions;
            this.roles = roles;
        }

        @CommandHandler
        void handle(QuestionCommand.CreateQuestionCommand command) throws Exception {
            TopicTeamRole role = roles.get(command.requester().playerId());
            questions.newInstance(() -> new QuestionAggregate(command, role));
        }

        @CommandHandler
        void handle(QuestionCommand.UpdateQuestionContentCommand command) {
            TopicTeamRole role = roles.get(command.requester().playerId());
            questions.load(command.questionId().value()).execute(question -> question.updateContent(command, role));
        }

        @CommandHandler
        void handle(QuestionCommand.UpdateQuestionCorrectAnswerCommand command) {
            TopicTeamRole role = roles.get(command.requester().playerId());
            questions.load(command.questionId().value())
                    .execute(question -> question.updateCorrectAnswer(command, role));
        }

        @CommandHandler
        void handle(QuestionCommand.ApproveQuestionCommand command) {
            TopicTeamRole role = roles.get(command.requester().playerId());
            questions.load(command.questionId().value()).execute(question -> question.approve(command, role));
        }

        @CommandHandler
        void handle(QuestionCommand.ReinstateQuestionCommand command) {
            TopicTeamRole role = roles.get(command.requester().playerId());
            questions.load(command.questionId().value()).execute(question -> question.reinstate(command, role));
        }

        @CommandHandler
        void handle(QuestionCommand.ArchiveQuestionCommand command) {
            TopicTeamRole role = roles.get(command.requester().playerId());
            questions.load(command.questionId().value()).execute(question -> question.archive(command, role));
        }

        @CommandHandler
        void handle(QuestionCommand.DeleteQuestionCommand command) {
            TopicTeamRole role = roles.get(command.requester().playerId());
            questions.load(command.questionId().value()).execute(question -> question.delete(command, role));
        }
    }

    QuestionAggregateTest() {
        Map<PlayerIdentifier, TopicTeamRole> roles = Map.of(
                AUTHOR, TopicTeamRole.WRITER,
                MANAGER, TopicTeamRole.CREATOR);
        fixture.registerAnnotatedCommandHandler(new TeamRoles(fixture.getRepository(), roles));
    }

    @Test
    void create_byAWriter_addsAPendingQuestion() {
        fixture.givenNoPriorActivity()
                .when(create(AUTHOR_PLAYER))
                .expectEvents(created());
    }

    @Test
    void create_byAStranger_isRejected() {
        fixture.givenNoPriorActivity()
                .when(create(Requester.player(new PlayerIdentifier("stranger"), true)))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void updateContent_newLanguage_isAdded() {
        QuestionContent english = content(Language.EN, "Capital of France?");
        fixture.given(created())
                .when(new QuestionCommand.UpdateQuestionContentCommand(QUESTION, AUTHOR_PLAYER, english, NOW))
                .expectEvents(new QuestionEvent.QuestionContentUpdatedEvent(QUESTION, TOPIC, english, AUTHOR, NOW));
    }

    @Test
    void updateContent_unchanged_isANoOp() {
        fixture.given(created())
                .when(new QuestionCommand.UpdateQuestionContentCommand(QUESTION, AUTHOR_PLAYER, FRENCH, NOW))
                .expectNoEvents();
    }

    @Test
    void updateContent_ofAnApprovedQuestion_byItsWriter_isRejected() {
        fixture.given(created(), approved())
                .when(new QuestionCommand.UpdateQuestionContentCommand(QUESTION, AUTHOR_PLAYER,
                        content(Language.FR, "Autre ?"), NOW))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void updateCorrectAnswer_recordsTheAnswer() {
        fixture.given(created())
                .when(new QuestionCommand.UpdateQuestionCorrectAnswerCommand(QUESTION, MANAGER_PLAYER,
                        QuestionChoice.B, NOW))
                .expectEvents(new QuestionEvent.QuestionCorrectAnswerUpdatedEvent(QUESTION, TOPIC, QuestionChoice.B,
                        MANAGER, NOW));
    }

    @Test
    void approve_byAManager_approves() {
        fixture.given(created())
                .when(new QuestionCommand.ApproveQuestionCommand(QUESTION, MANAGER_PLAYER, NOW))
                .expectEvents(approved());
    }

    @Test
    void approve_byAWriter_isRejected() {
        fixture.given(created())
                .when(new QuestionCommand.ApproveQuestionCommand(QUESTION, AUTHOR_PLAYER, NOW))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void approve_twice_isRejected() {
        fixture.given(created(), approved())
                .when(new QuestionCommand.ApproveQuestionCommand(QUESTION, MANAGER_PLAYER, NOW))
                .expectException(QuestionProblems.QuestionAlreadyApprovedProblem.class);
    }

    @Test
    void suspend_approvedQuestion_bySystem_suspends() {
        fixture.given(created(), approved())
                .when(suspend(NOW))
                .expectEvents(new QuestionEvent.QuestionSuspendedEvent(QUESTION, TOPIC,
                        QuestionSuspensionReason.AUTO_REPORT_THRESHOLD, NOTE, Requester.system().playerId(),
                        NOW));
    }

    @Test
    void suspend_pendingQuestion_isANoOp() {
        fixture.given(created())
                .when(suspend(NOW))
                .expectNoEvents();
    }

    @Test
    void suspend_forAReportBeforeTheLastReinstatement_isANoOp() {
        Instant reinstatedAt = NOW.plusSeconds(60);
        fixture.given(created(), approved(), suspended(),
                        new QuestionEvent.QuestionReinstatedEvent(QUESTION, TOPIC, null, MANAGER, reinstatedAt))
                .when(suspend(NOW))
                .expectNoEvents();
    }

    @Test
    void reinstate_suspendedQuestion_approvesItAgain() {
        fixture.given(created(), approved(), suspended())
                .when(new QuestionCommand.ReinstateQuestionCommand(QUESTION, MANAGER_PLAYER, OK, NOW))
                .expectEvents(new QuestionEvent.QuestionReinstatedEvent(QUESTION, TOPIC, OK, MANAGER, NOW));
    }

    @Test
    void archive_byAManager_archives() {
        fixture.given(created())
                .when(new QuestionCommand.ArchiveQuestionCommand(QUESTION, MANAGER_PLAYER, OK, NOW))
                .expectEvents(new QuestionEvent.QuestionArchivedEvent(QUESTION, TOPIC, OK, MANAGER, NOW));
    }

    @Test
    void delete_byItsWriter_whilePending_deletes() {
        fixture.given(created())
                .when(new QuestionCommand.DeleteQuestionCommand(QUESTION, AUTHOR_PLAYER, NOW))
                .expectEvents(new QuestionEvent.QuestionDeletedEvent(QUESTION, TOPIC, AUTHOR, NOW));
    }

    @Test
    void updateDifficulty_unchanged_isANoOp() {
        fixture.given(created(), new QuestionEvent.QuestionDifficultyUpdatedEvent(QUESTION, TOPIC,
                        QuestionDifficulty.EASY, NOW))
                .when(new QuestionCommand.UpdateQuestionDifficultyCommand(QUESTION, QuestionDifficulty.EASY, NOW))
                .expectNoEvents();
    }

    private static QuestionCommand.CreateQuestionCommand create(Requester requester) {
        return new QuestionCommand.CreateQuestionCommand(QUESTION, requester, TOPIC, CONTENTS,
                QuestionChoice.A, null, NOW);
    }

    private static QuestionCommand.SuspendQuestionCommand suspend(Instant reportedAt) {
        return new QuestionCommand.SuspendQuestionCommand(QUESTION, Requester.system(),
                QuestionSuspensionReason.AUTO_REPORT_THRESHOLD, NOTE, reportedAt, NOW);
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
                QuestionSuspensionReason.AUTO_REPORT_THRESHOLD, null, Requester.system().playerId(), NOW);
    }

    private static QuestionContent content(Language language, String text) {
        QuestionAnswers answers = new QuestionAnswers(Map.of(
                QuestionChoice.A, "Paris",
                QuestionChoice.B, "Lyon",
                QuestionChoice.C, "Lille",
                QuestionChoice.D, "Nice"));
        return new QuestionContent(language, new QuestionText(text), answers, null);
    }
}
