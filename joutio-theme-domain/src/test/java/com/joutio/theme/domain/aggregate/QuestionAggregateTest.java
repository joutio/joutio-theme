package com.joutio.theme.domain.aggregate;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.joutio.axon.test.JoutioAxonMatchers;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.command.QuestionCommand;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionPatch;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import org.axonframework.eventhandling.EventMessage;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.hamcrest.Matcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** {@link QuestionAggregate} : création, modification par correctif, statuts et droits de l'équipe. */
class QuestionAggregateTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final String QUESTION_ID = "q-1";
    private static final String TOPIC_ID = "topic-1";
    private static final String CREATOR = "creator";
    private static final String AUTHOR = "writer";
    private static final String MANAGER = "manager";

    private final AggregateTestFixture<QuestionAggregate> fixture =
            new AggregateTestFixture<>(QuestionAggregate.class);
    private final TopicTeamRepositoryPort teams = mock(TopicTeamRepositoryPort.class);

    @BeforeEach
    void setUp() {
        when(teams.members(TOPIC_ID)).thenReturn(Map.of(CREATOR, TopicTeamRole.CREATOR,
                AUTHOR, TopicTeamRole.WRITER, MANAGER, TopicTeamRole.ADMIN));
        fixture.registerInjectableResource(teams);
    }

    @Test
    void create_byAMember_appliesCreatedEvent() {
        fixture.givenNoPriorActivity()
                .when(new QuestionCommand.CreateQuestionCommand(QUESTION_ID, Requester.player(AUTHOR, false),
                        TOPIC_ID, Map.of(Language.FR, french("Capitale ?")), QuestionChoice.A, ""))
                .expectEventsMatching(single(QuestionEvent.QuestionCreatedEvent.class,
                        e -> AUTHOR.equals(e.creatorId()) && e.imageUrl() == null
                                && e.contents().containsKey(Language.FR)));
    }

    @Test
    void create_byAStranger_rejects() {
        fixture.givenNoPriorActivity()
                .when(new QuestionCommand.CreateQuestionCommand(QUESTION_ID, Requester.player("stranger", true),
                        TOPIC_ID, Map.of(Language.FR, french("Capitale ?")), QuestionChoice.A, null))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void create_withThreeAnswers_rejects() {
        QuestionContent content = new QuestionContent(Language.FR, "Capitale ?",
                Map.of(QuestionChoice.A, "Paris", QuestionChoice.B, "Lyon", QuestionChoice.C, "Nice"), null);
        fixture.givenNoPriorActivity()
                .when(new QuestionCommand.CreateQuestionCommand(QUESTION_ID, Requester.system(), TOPIC_ID,
                        Map.of(Language.FR, content), QuestionChoice.A, null))
                .expectException(QuestionProblems.QuestionAnswersInvalidProblem.class);
    }

    @Test
    void edit_addsATranslationAndKeepsTheOthers() {
        fixture.given(created())
                .when(new QuestionCommand.EditQuestionCommand(QUESTION_ID, Requester.player(AUTHOR, false),
                        new QuestionPatch(Map.of(Language.EN, QuestionPatch.Content.of(english())), null, null)))
                .expectEventsMatching(single(QuestionEvent.QuestionEditedEvent.class,
                        e -> e.contents().keySet().equals(java.util.Set.of(Language.FR, Language.EN))
                                && e.correctAnswer() == QuestionChoice.A));
    }

    @Test
    void edit_changesOnlyTheTextOfALanguage() {
        fixture.given(created())
                .when(new QuestionCommand.EditQuestionCommand(QUESTION_ID, Requester.player(AUTHOR, false),
                        new QuestionPatch(Map.of(Language.FR, new QuestionPatch.Content("Ville ?", null, null)),
                                null, null)))
                .expectEventsMatching(single(QuestionEvent.QuestionEditedEvent.class,
                        e -> "Ville ?".equals(e.contents().get(Language.FR).text())
                                && e.contents().get(Language.FR).answers().size() == 4));
    }

    @Test
    void edit_aNewLanguageWithoutAnswers_rejects() {
        fixture.given(created())
                .when(new QuestionCommand.EditQuestionCommand(QUESTION_ID, Requester.player(AUTHOR, false),
                        new QuestionPatch(Map.of(Language.EN, new QuestionPatch.Content("Capital?", null, null)),
                                null, null)))
                .expectException(QuestionProblems.QuestionAnswersInvalidProblem.class);
    }

    @Test
    void edit_withoutChange_emitsNothing() {
        fixture.given(created())
                .when(new QuestionCommand.EditQuestionCommand(QUESTION_ID, Requester.player(AUTHOR, false),
                        new QuestionPatch(Map.of(Language.FR, new QuestionPatch.Content("Capitale ?", null, null)), QuestionChoice.A, null)))
                .expectNoEvents();
    }

    @Test
    void edit_withAnImageUrlTooLong_rejects() {
        fixture.given(created())
                .when(new QuestionCommand.EditQuestionCommand(QUESTION_ID, Requester.system(),
                        new QuestionPatch(null, null, "x".repeat(2000))))
                .expectException(QuestionProblems.QuestionImageUrlTooLongProblem.class);
    }

    @Test
    void edit_byTheAuthorOfAnApprovedQuestion_rejects() {
        fixture.given(created(), status(QuestionStatus.APPROVED, QuestionStatus.PENDING))
                .when(new QuestionCommand.EditQuestionCommand(QUESTION_ID, Requester.player(AUTHOR, true),
                        new QuestionPatch(null, QuestionChoice.B, null)))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void edit_byAPremiumManagerOfAnApprovedQuestion_applies() {
        fixture.given(created(), status(QuestionStatus.APPROVED, QuestionStatus.PENDING))
                .when(new QuestionCommand.EditQuestionCommand(QUESTION_ID, Requester.player(MANAGER, true),
                        new QuestionPatch(null, QuestionChoice.B, null)))
                .expectEventsMatching(single(QuestionEvent.QuestionEditedEvent.class,
                        e -> e.correctAnswer() == QuestionChoice.B));
    }

    @Test
    void approve_isForManagers() {
        fixture.given(created())
                .when(new QuestionCommand.ApproveQuestionCommand(QUESTION_ID, Requester.player(AUTHOR, true)))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
        fixture.given(created())
                .when(new QuestionCommand.ApproveQuestionCommand(QUESTION_ID, Requester.player(CREATOR, false)))
                .expectEventsMatching(single(QuestionEvent.QuestionStatusChangedEvent.class,
                        e -> e.status() == QuestionStatus.APPROVED && e.previousStatus() == QuestionStatus.PENDING
                                && TOPIC_ID.equals(e.topicId())));
    }

    @Test
    void reject_carriesItsReason_thenResubmitReturnsToPending() {
        fixture.given(created())
                .when(new QuestionCommand.RejectQuestionCommand(QUESTION_ID, Requester.player(CREATOR, false),
                        "Faux"))
                .expectEventsMatching(single(QuestionEvent.QuestionStatusChangedEvent.class,
                        e -> e.status() == QuestionStatus.REJECTED && "Faux".equals(e.reason())));
        fixture.given(created(), status(QuestionStatus.REJECTED, QuestionStatus.PENDING))
                .when(new QuestionCommand.ResubmitQuestionCommand(QUESTION_ID, Requester.player(AUTHOR, false)))
                .expectEventsMatching(single(QuestionEvent.QuestionStatusChangedEvent.class,
                        e -> e.status() == QuestionStatus.PENDING));
    }

    @Test
    void suspend_appliesToAnApprovedQuestionOnly() {
        fixture.given(created(), status(QuestionStatus.APPROVED, QuestionStatus.PENDING))
                .when(suspend(NOW))
                .expectEventsMatching(single(QuestionEvent.QuestionStatusChangedEvent.class,
                        e -> e.status() == QuestionStatus.SUSPENDED
                                && e.suspensionReason() == QuestionSuspensionReason.AUTO_REPORT_THRESHOLD));
        fixture.given(created())
                .when(suspend(NOW))
                .expectNoEvents();
    }

    @Test
    void suspend_ignoresAReportOlderThanTheLastReinstatement() {
        Instant reinstatedAt = NOW.plusSeconds(60);
        fixture.given(created(), status(QuestionStatus.APPROVED, QuestionStatus.PENDING),
                        status(QuestionStatus.SUSPENDED, QuestionStatus.APPROVED),
                        new QuestionEvent.QuestionStatusChangedEvent(QUESTION_ID, TOPIC_ID, QuestionStatus.APPROVED,
                                QuestionStatus.SUSPENDED, null, null, null, CREATOR, reinstatedAt))
                .when(suspend(NOW))
                .expectNoEvents();
    }

    @Test
    void suspend_isForStaff() {
        fixture.given(created(), status(QuestionStatus.APPROVED, QuestionStatus.PENDING))
                .when(new QuestionCommand.SuspendQuestionCommand(QUESTION_ID, Requester.player(CREATOR, true),
                        QuestionSuspensionReason.AUTO_REPORT_THRESHOLD, null, null))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void reinstate_archive_andRestore() {
        fixture.given(created(), status(QuestionStatus.SUSPENDED, QuestionStatus.APPROVED))
                .when(new QuestionCommand.ReinstateQuestionCommand(QUESTION_ID, Requester.player(CREATOR, false),
                        "Corrigée"))
                .expectEventsMatching(single(QuestionEvent.QuestionStatusChangedEvent.class,
                        e -> e.status() == QuestionStatus.APPROVED && "Corrigée".equals(e.note())));
        fixture.given(created())
                .when(new QuestionCommand.ArchiveQuestionCommand(QUESTION_ID, Requester.player(AUTHOR, false), null))
                .expectEventsMatching(single(QuestionEvent.QuestionStatusChangedEvent.class,
                        e -> e.status() == QuestionStatus.ARCHIVED));
        fixture.given(created(), status(QuestionStatus.ARCHIVED, QuestionStatus.PENDING))
                .when(new QuestionCommand.RestoreQuestionCommand(QUESTION_ID, Requester.player(CREATOR, false), null))
                .expectEventsMatching(single(QuestionEvent.QuestionStatusChangedEvent.class,
                        e -> e.status() == QuestionStatus.PENDING));
    }

    @Test
    void updateDifficulty_isIdempotent() {
        fixture.given(created(), new QuestionEvent.QuestionDifficultyUpdatedEvent(QUESTION_ID,
                        QuestionDifficulty.EASY, NOW))
                .when(new QuestionCommand.UpdateQuestionDifficultyCommand(QUESTION_ID, QuestionDifficulty.EASY))
                .expectNoEvents();
    }

    @Test
    void delete_marksTheAggregateDeleted() {
        fixture.given(created())
                .when(new QuestionCommand.DeleteQuestionCommand(QUESTION_ID, Requester.system()))
                .expectEventsMatching(single(QuestionEvent.QuestionDeletedEvent.class, e -> true))
                .expectMarkedDeleted();
    }

    private static QuestionCommand.SuspendQuestionCommand suspend(Instant reportedAt) {
        return new QuestionCommand.SuspendQuestionCommand(QUESTION_ID, Requester.system(),
                QuestionSuspensionReason.AUTO_REPORT_THRESHOLD, "3 signalements", reportedAt);
    }

    private static QuestionEvent.QuestionCreatedEvent created() {
        return new QuestionEvent.QuestionCreatedEvent(QUESTION_ID, TOPIC_ID,
                Map.of(Language.FR, french("Capitale ?")), QuestionChoice.A, null, AUTHOR, NOW);
    }

    private static QuestionEvent.QuestionStatusChangedEvent status(QuestionStatus status, QuestionStatus previous) {
        return new QuestionEvent.QuestionStatusChangedEvent(QUESTION_ID, TOPIC_ID, status, previous, null, null,
                null, CREATOR, NOW);
    }

    private static QuestionContent french(String text) {
        return new QuestionContent(Language.FR, text, Map.of(QuestionChoice.A, "Paris", QuestionChoice.B, "Lyon",
                QuestionChoice.C, "Nice", QuestionChoice.D, "Lille"), null);
    }

    private static QuestionContent english() {
        return new QuestionContent(Language.EN, "Capital?", Map.of(QuestionChoice.A, "Paris", QuestionChoice.B,
                "Lyon", QuestionChoice.C, "Nice", QuestionChoice.D, "Lille"), null);
    }

    @SuppressWarnings("unchecked")
    private static <E> Matcher<? extends List<? super EventMessage<?>>> single(Class<E> type, Predicate<E> predicate) {
        return JoutioAxonMatchers.singlePayloadMatching(type, e -> predicate.test((E) e));
    }
}
