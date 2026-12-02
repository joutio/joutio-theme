package com.joutio.theme.domain.aggregate;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.joutio.axon.test.JoutioAxonMatchers;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.command.TopicCommand;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDetails;
import com.joutio.theme.domain.model.TopicPatch;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.axonframework.eventhandling.EventMessage;
import org.hamcrest.Matcher;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** {@link TopicAggregate} : création, modification par correctif, états, équipe et droits. */
class TopicAggregateTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final String TOPIC_ID = "t-1";
    private static final String OWNER = "creator-1";
    private static final TopicDetails DETAILS = new TopicDetails(Map.of(Language.FR, "Cinéma"),
            Map.of(Language.FR, "Tout le cinéma"), TopicCategory.MOVIES, null, null, null, Map.of(), false);

    private final AggregateTestFixture<TopicAggregate> fixture = new AggregateTestFixture<>(TopicAggregate.class);
    private final QuestionRepositoryPort questions = mock(QuestionRepositoryPort.class);

    @BeforeEach
    void setUp() {
        fixture.registerInjectableResource(questions);
    }

    @Test
    void create_appliesCreatedEventWithDetails() {
        fixture.givenNoPriorActivity()
                .when(create("Cinéma", false, Requester.player(OWNER, false)))
                .expectEventsMatching(single(TopicEvent.TopicCreatedEvent.class,
                        e -> OWNER.equals(e.creatorId()) && e.details().category() == TopicCategory.MOVIES
                                && "Cinéma".equals(e.details().names().get(Language.FR))));
    }

    @Test
    void create_withBlankName_rejects() {
        fixture.givenNoPriorActivity()
                .when(create("   ", false, Requester.player(OWNER, false)))
                .expectException(TopicProblems.TopicNameEmptyProblem.class);
    }

    @Test
    void create_officialByAPlayer_rejects() {
        fixture.givenNoPriorActivity()
                .when(create("Cinéma", true, Requester.player(OWNER, true)))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void edit_appliesOnlyTheChangedFieldsAndKeepsTheRest() {
        fixture.given(created())
                .when(new TopicCommand.EditTopicCommand(TOPIC_ID, Requester.player(OWNER, false),
                        new TopicPatch(Map.of(Language.EN, "Movies"), null, null, null, "https://b/1.webp", null,
                                null)))
                .expectEventsMatching(single(TopicEvent.TopicEditedEvent.class,
                        e -> "Movies".equals(e.details().names().get(Language.EN))
                                && "Cinéma".equals(e.details().names().get(Language.FR))
                                && "https://b/1.webp".equals(e.details().bannerUrl())
                                && "Tout le cinéma".equals(e.details().descriptions().get(Language.FR))));
    }

    @Test
    void edit_blankUrlClearsIt() {
        fixture.given(created(), edited(new TopicDetails(DETAILS.names(), DETAILS.descriptions(), DETAILS.category(),
                        null, null, "https://p/1.svg", Map.of(), false)))
                .when(new TopicCommand.EditTopicCommand(TOPIC_ID, Requester.player(OWNER, false),
                        new TopicPatch(null, null, null, null, null, "", null)))
                .expectEventsMatching(single(TopicEvent.TopicEditedEvent.class,
                        e -> e.details().pictogramUrl() == null));
    }

    @Test
    void edit_withoutChange_emitsNothing() {
        fixture.given(created())
                .when(new TopicCommand.EditTopicCommand(TOPIC_ID, Requester.player(OWNER, false),
                        new TopicPatch(Map.of(Language.FR, "Cinéma"), null, TopicCategory.MOVIES, null, null, null,
                                null)))
                .expectNoEvents();
    }

    @Test
    void edit_byANonMember_rejects() {
        fixture.given(created())
                .when(new TopicCommand.EditTopicCommand(TOPIC_ID, Requester.player("stranger", true),
                        new TopicPatch(Map.of(Language.FR, "Autre"), null, null, null, null, null, null)))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void edit_byAnAdminWithoutPremium_rejects() {
        fixture.given(created(), member("admin", TopicTeamRole.ADMIN))
                .when(new TopicCommand.EditTopicCommand(TOPIC_ID, Requester.player("admin", false),
                        new TopicPatch(Map.of(Language.FR, "Autre"), null, null, null, null, null, null)))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void edit_byAPremiumAdmin_applies() {
        fixture.given(created(), member("admin", TopicTeamRole.ADMIN))
                .when(new TopicCommand.EditTopicCommand(TOPIC_ID, Requester.player("admin", true),
                        new TopicPatch(Map.of(Language.FR, "Autre"), null, null, null, null, null, null)))
                .expectEventsMatching(single(TopicEvent.TopicEditedEvent.class,
                        e -> "Autre".equals(e.details().names().get(Language.FR))));
    }

    @Test
    void setOfficial_isStaffOnlyAndIdempotent() {
        fixture.given(created())
                .when(new TopicCommand.SetTopicOfficialCommand(TOPIC_ID, Requester.player(OWNER, true), true))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
        fixture.given(created(), edited(DETAILS.withOfficial(true)))
                .when(new TopicCommand.SetTopicOfficialCommand(TOPIC_ID, Requester.staff("admin-joutio"), true))
                .expectNoEvents();
    }

    @Test
    void publish_withEnoughQuestions_publishes() {
        when(questions.countPlayableByTopicId(TOPIC_ID)).thenReturn(7);
        fixture.given(created())
                .when(new TopicCommand.PublishTopicCommand(TOPIC_ID, Requester.player(OWNER, false)))
                .expectEventsMatching(single(TopicEvent.TopicStatusChangedEvent.class,
                        e -> e.status() == TopicStatus.PUBLISHED && !e.closed()));
    }

    @Test
    void publish_withoutEnoughQuestions_rejects() {
        when(questions.countPlayableByTopicId(TOPIC_ID)).thenReturn(6);
        fixture.given(created())
                .when(new TopicCommand.PublishTopicCommand(TOPIC_ID, Requester.player(OWNER, false)))
                .expectException(QuestionProblems.NotEnoughApprovedQuestionsProblem.class);
    }

    @Test
    void draft_onlyAffectsAPublishedTopic() {
        fixture.given(created(), status(TopicStatus.PUBLISHED, false))
                .when(new TopicCommand.DraftTopicCommand(TOPIC_ID, Requester.player(OWNER, false),
                        TopicAggregate.AUTHOR_REQUEST))
                .expectEventsMatching(single(TopicEvent.TopicStatusChangedEvent.class,
                        e -> e.status() == TopicStatus.DRAFT
                                && TopicAggregate.AUTHOR_REQUEST.equals(e.reason())));
        fixture.given(created())
                .when(new TopicCommand.DraftTopicCommand(TOPIC_ID, Requester.system(), "INSUFFICIENT_QUESTIONS"))
                .expectNoEvents();
    }

    @Test
    void close_draftsAndBlocksPublicationUntilReopened() {
        fixture.given(created(), status(TopicStatus.PUBLISHED, false))
                .when(new TopicCommand.CloseTopicCommand(TOPIC_ID, Requester.staff("admin-joutio"), "Copie"))
                .expectEventsMatching(single(TopicEvent.TopicStatusChangedEvent.class,
                        e -> e.status() == TopicStatus.DRAFT && e.closed() && "Copie".equals(e.reason())));
        when(questions.countPlayableByTopicId(TOPIC_ID)).thenReturn(7);
        fixture.given(created(), status(TopicStatus.DRAFT, true))
                .when(new TopicCommand.PublishTopicCommand(TOPIC_ID, Requester.player(OWNER, false)))
                .expectException(TopicProblems.TopicClosedProblem.class);
        fixture.given(created(), status(TopicStatus.DRAFT, true))
                .when(new TopicCommand.ReopenTopicCommand(TOPIC_ID, Requester.staff("admin-joutio")))
                .expectEventsMatching(single(TopicEvent.TopicStatusChangedEvent.class,
                        e -> e.status() == TopicStatus.DRAFT && !e.closed()));
    }

    @Test
    void delete_isForTheCreatorOfADraft() {
        fixture.given(created())
                .when(new TopicCommand.DeleteTopicCommand(TOPIC_ID, Requester.player(OWNER, false)))
                .expectEventsMatching(single(TopicEvent.TopicDeletedEvent.class, e -> true))
                .expectMarkedDeleted();
        fixture.given(created(), member("writer", TopicTeamRole.WRITER))
                .when(new TopicCommand.DeleteTopicCommand(TOPIC_ID, Requester.player("writer", true)))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
        fixture.given(created(), status(TopicStatus.PUBLISHED, false))
                .when(new TopicCommand.DeleteTopicCommand(TOPIC_ID, Requester.player(OWNER, false)))
                .expectException(TopicProblems.TopicNotInDraftProblem.class);
    }

    @Test
    void setMember_requiresAPremiumManager() {
        fixture.given(created())
                .when(new TopicCommand.SetTopicMemberCommand(TOPIC_ID, Requester.player(OWNER, false), "w",
                        TopicTeamRole.WRITER, false))
                .expectException(TopicProblems.TopicPremiumRequiredProblem.class);
        fixture.given(created())
                .when(new TopicCommand.SetTopicMemberCommand(TOPIC_ID, Requester.player(OWNER, true), "w",
                        TopicTeamRole.WRITER, false))
                .expectEventsMatching(single(TopicEvent.TopicMemberSetEvent.class,
                        e -> "w".equals(e.userId()) && e.role() == TopicTeamRole.WRITER));
    }

    @Test
    void setMember_asAdminRequiresAPremiumMember() {
        fixture.given(created())
                .when(new TopicCommand.SetTopicMemberCommand(TOPIC_ID, Requester.player(OWNER, true), "a",
                        TopicTeamRole.ADMIN, false))
                .expectException(TopicProblems.TopicPremiumRequiredProblem.class);
    }

    @Test
    void setMember_withTheSameRole_emitsNothing() {
        fixture.given(created(), member("w", TopicTeamRole.WRITER))
                .when(new TopicCommand.SetTopicMemberCommand(TOPIC_ID, Requester.player(OWNER, true), "w",
                        TopicTeamRole.WRITER, false))
                .expectNoEvents();
    }

    @Test
    void writerCannotManageTheTeam() {
        fixture.given(created(), member("w", TopicTeamRole.WRITER))
                .when(new TopicCommand.SetTopicMemberCommand(TOPIC_ID, Requester.player("w", true), "x",
                        TopicTeamRole.WRITER, false))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void removeMember_neverRemovesTheCreator() {
        fixture.given(created())
                .when(new TopicCommand.RemoveTopicMemberCommand(TOPIC_ID, Requester.system(), OWNER))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
        fixture.given(created(), member("w", TopicTeamRole.WRITER))
                .when(new TopicCommand.RemoveTopicMemberCommand(TOPIC_ID, Requester.system(), "w"))
                .expectEventsMatching(single(TopicEvent.TopicMemberRemovedEvent.class, e -> "w".equals(e.userId())));
    }

    private static TopicCommand.CreateTopicCommand create(String name, boolean official, Requester requester) {
        return new TopicCommand.CreateTopicCommand(TOPIC_ID, requester, Map.of(Language.FR, name),
                Map.of(Language.FR, "Tout le cinéma"), TopicCategory.MOVIES, null, null, null, official);
    }

    private static TopicEvent.TopicCreatedEvent created() {
        return new TopicEvent.TopicCreatedEvent(TOPIC_ID, OWNER, DETAILS, NOW);
    }

    private static TopicEvent.TopicEditedEvent edited(TopicDetails details) {
        return new TopicEvent.TopicEditedEvent(TOPIC_ID, details, OWNER, NOW);
    }

    private static TopicEvent.TopicStatusChangedEvent status(TopicStatus status, boolean closed) {
        return new TopicEvent.TopicStatusChangedEvent(TOPIC_ID, status, closed, null, OWNER, NOW);
    }

    private static TopicEvent.TopicMemberSetEvent member(String userId, TopicTeamRole role) {
        return new TopicEvent.TopicMemberSetEvent(TOPIC_ID, userId, role, OWNER, NOW);
    }

    @SuppressWarnings("unchecked")
    private static <E> Matcher<? extends List<? super EventMessage<?>>> single(Class<E> type, Predicate<E> predicate) {
        return JoutioAxonMatchers.singlePayloadMatching(type, e -> predicate.test((E) e));
    }
}
