package com.joutio.theme.application.handler.query;

import com.joutio.microservice.core.domain.model.search.FilterOperator;
import com.joutio.microservice.core.domain.model.search.SortDirection;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.microservice.core.infrastructure.in.api.request.FilterRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.PageRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.SortRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.application.port.out.ImageReferenceRepositoryPort;
import com.joutio.theme.application.port.out.PlayerRightsRepositoryPort;
import com.joutio.theme.application.port.out.QuestionReportCountRepositoryPort;
import com.joutio.theme.application.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.application.port.out.QuestionRepositoryPort;
import com.joutio.theme.application.port.out.TopicCardRepositoryPort;
import com.joutio.theme.application.port.out.TopicModerationRepositoryPort;
import com.joutio.theme.application.port.out.TopicPlayedGameRepositoryPort;
import com.joutio.theme.application.port.out.TopicPopularityRepositoryPort;
import com.joutio.theme.application.port.out.TopicRepositoryPort;
import com.joutio.theme.application.service.WorkshopViews;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.PlayerPlan;
import com.joutio.theme.domain.model.QuestionAction;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.RequesterRights;
import com.joutio.theme.domain.model.TopicAction;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDescriptions;
import com.joutio.theme.domain.model.TopicName;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeam;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicTitles;
import com.joutio.theme.domain.query.EditorQuestion;
import com.joutio.theme.domain.query.Question;
import com.joutio.theme.domain.query.QuestionQuery;
import com.joutio.theme.domain.query.QuestionReportCount;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.domain.query.TopicCard;
import com.joutio.theme.domain.query.TopicModeration;
import com.joutio.theme.domain.query.TopicQuery;
import com.joutio.theme.domain.query.WorkshopQuestion;
import com.joutio.theme.domain.query.WorkshopTopic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** L'atelier vu par un lecteur : droits, questions restreintes, actions servies. */
class WorkshopQueriesTest {

    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");
    private static final PlayerIdentifier CREATOR = new PlayerIdentifier("creator");
    private static final PlayerIdentifier WRITER = new PlayerIdentifier("writer");
    private static final PlayerIdentifier STRANGER = new PlayerIdentifier("stranger");
    private static final Instant NOW = Instant.parse("2026-12-22T10:00:00Z");

    private final PlayerRightsRepositoryPort rights = mock(PlayerRightsRepositoryPort.class);
    private final TopicRepositoryPort topics = mock(TopicRepositoryPort.class);
    private final QuestionRepositoryPort questions = mock(QuestionRepositoryPort.class);
    private final TopicModerationRepositoryPort moderations = mock(TopicModerationRepositoryPort.class);
    private final TopicCardRepositoryPort cards = mock(TopicCardRepositoryPort.class);
    private final WorkshopViews workshops = new WorkshopViews(rights, topics, questions, moderations);
    private final QuestionQueryHandler questionHandler = new QuestionQueryHandler(questions, topics,
            mock(QuestionReportRepositoryPort.class), mock(QuestionReportCountRepositoryPort.class), workshops);
    private final TopicQueryHandler topicHandler = new TopicQueryHandler(topics, cards,
            mock(TopicPopularityRepositoryPort.class), workshops, mock(TopicPlayedGameRepositoryPort.class),
            mock(ImageReferenceRepositoryPort.class));

    @BeforeEach
    void aPublishedTopicWithAWriter() {
        for (PlayerIdentifier player : List.of(CREATOR, WRITER, STRANGER)) {
            when(rights.rightsOf(player)).thenReturn(RequesterRights.of(player, PlayerPlan.FREE, false));
        }
        when(topics.findById(TOPIC)).thenReturn(Optional.of(topic()));
        when(topics.countByCreatorAndStatus(CREATOR, TopicStatus.PUBLISHED)).thenReturn(1L);
        when(moderations.find(TOPIC)).thenReturn(Optional.of(new TopicModeration(TOPIC, 2, 1, 0, 3)));
    }

    @Test
    void aWriter_seesOnlyHisQuestions_newestFirst_withWhatHeMayDo() {
        EditorQuestion pending = question("q-1", WRITER, QuestionStatus.PENDING);
        when(questions.searchEditorQuestions(any())).thenReturn(page(pending));

        SearchResponse<WorkshopQuestion> result = questionHandler.handle(
                new QuestionQuery.GetEditorQuestionsQuery(TOPIC, WRITER, SearchRequest.of(List.of(), List.of(),
                        new PageRequest(0, 10))));

        ArgumentCaptor<SearchRequest> sent = ArgumentCaptor.forClass(SearchRequest.class);
        verify(questions).searchEditorQuestions(sent.capture());
        assertThat(sent.getValue().filters()).containsExactlyInAnyOrder(
                new FilterRequest("topicId", FilterOperator.EQUALS, TOPIC.value(), null, null),
                new FilterRequest("creatorId", FilterOperator.EQUALS, WRITER.value(), null, null));
        assertThat(sent.getValue().sorts()).containsExactly(new SortRequest("createdAt", SortDirection.DESC));
        assertThat(result.content()).singleElement().satisfies(question ->
                assertThat(question.actions()).containsExactlyInAnyOrder(
                        QuestionAction.EDIT, QuestionAction.ARCHIVE, QuestionAction.DELETE));
    }

    @Test
    void aStranger_isRefusedTheQuestions() {
        assertThatThrownBy(() -> questionHandler.handle(new QuestionQuery.GetEditorQuestionsQuery(TOPIC, STRANGER,
                SearchRequest.of(List.of(), List.of(), new PageRequest(0, 10)))))
                .isInstanceOf(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void theCreator_seesHisTopicWithItsModerationAndPlayableQuestions() {
        when(questions.countByTopicAndStatusIn(any(), anyCollection())).thenReturn(9L);

        WorkshopTopic workshop = topicHandler.handle(new TopicQuery.GetTopicWorkshopQuery(TOPIC, CREATOR));

        assertThat(workshop.role()).isEqualTo(TopicTeamRole.CREATOR);
        assertThat(workshop.actions()).contains(TopicAction.EDIT, TopicAction.UNPUBLISH, TopicAction.MODERATE);
        assertThat(workshop.todo()).isEqualTo(3);
        assertThat(workshop.countedQuestions()).isEqualTo(9);
        assertThat(workshop.maxQuestions()).isEqualTo(PlayerPlan.FREE.maxQuestionsPerTopic());
        assertThat(workshop.frozen()).isFalse();
    }

    @Test
    void aWriter_hasNothingToModerate() {
        WorkshopTopic workshop = topicHandler.handle(new TopicQuery.GetTopicWorkshopQuery(TOPIC, WRITER));

        assertThat(workshop.actions()).containsExactly(TopicAction.ADD_QUESTION);
        assertThat(workshop.todo()).isZero();
    }

    @Test
    void aPublishedName_isFoundWithoutAccentsNorCase() {
        TopicCard card = new TopicCard(TOPIC, names("Antiquité romaine"), TopicDescriptions.NONE,
                TopicCategory.HISTORY, null, null, 0, 0, 7, TopicStatus.PUBLISHED, false, CREATOR,
                TopicTitles.NONE);
        when(cards.findPublished()).thenReturn(List.of(card));

        assertThat(topicHandler.handle(new TopicQuery.FindPublishedTopicByNameQuery("antiquite ROMAINE")))
                .isEqualTo(card);
        assertThat(topicHandler.handle(new TopicQuery.FindPublishedTopicByNameQuery("Antiquité"))).isNull();
    }

    private static Topic topic() {
        return Topic.builder()
                .topicId(TOPIC)
                .names(names("Rome"))
                .status(TopicStatus.PUBLISHED)
                .creatorId(CREATOR)
                .team(TopicTeam.createdBy(CREATOR).with(WRITER, TopicTeamRole.WRITER))
                .updatedAt(NOW)
                .build();
    }

    private static TopicNames names(String french) {
        return new TopicNames(Map.of(Language.FR, new TopicName(french)));
    }

    private static EditorQuestion question(String id, PlayerIdentifier author, QuestionStatus status) {
        QuestionIdentifier questionId = new QuestionIdentifier(id);
        Question question = Question.builder()
                .questionId(questionId)
                .topicId(TOPIC)
                .status(status)
                .creatorId(author)
                .createdAt(NOW)
                .updatedAt(NOW)
                .build();
        return EditorQuestion.of(question, QuestionReportCount.none(questionId, TOPIC));
    }

    private static SearchResponse<EditorQuestion> page(EditorQuestion question) {
        return new SearchResponse<>(List.of(question), 0, 10, 1, 1, List.of(), true, true, false);
    }
}
