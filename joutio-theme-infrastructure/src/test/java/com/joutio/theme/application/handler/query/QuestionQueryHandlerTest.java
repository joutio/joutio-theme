package com.joutio.theme.application.handler.query;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionLanguageCoverage;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.query.QuestionQuery;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

class QuestionQueryHandlerTest {

    private final QuestionRepositoryPort repository = mock(QuestionRepositoryPort.class);
    private final com.joutio.theme.domain.port.out.TopicRepositoryPort topics =
            mock(com.joutio.theme.domain.port.out.TopicRepositoryPort.class);
    private final com.joutio.theme.domain.port.out.TopicTeamRepositoryPort teams =
            mock(com.joutio.theme.domain.port.out.TopicTeamRepositoryPort.class);
    private final com.joutio.theme.domain.port.out.QuestionReportRepositoryPort reports =
            mock(com.joutio.theme.domain.port.out.QuestionReportRepositoryPort.class);
    private final QuestionQueryHandler handler = new QuestionQueryHandler(repository, topics, teams, reports);

    @Test
    void topicQuestions_givesAWriterOnlyTheirOwnQuestions() {
        when(teams.members("topic-1")).thenReturn(java.util.Map.of(
                "writer", com.joutio.theme.domain.model.TopicTeamRole.WRITER));
        when(repository.findByTopicId("topic-1")).thenReturn(List.of(question("q-1", "writer"),
                question("q-2", "other")));
        when(reports.findCountsByQuestionIds(List.of("q-1"))).thenReturn(List.of());

        var questions = handler.handle(new QuestionQuery.GetTopicQuestionsQuery("topic-1",
                com.joutio.theme.domain.model.Requester.player("writer", false)));

        assertThat(questions).extracting(com.joutio.theme.domain.model.QuestionEditorResponse::questionId)
                .containsExactly("q-1");
    }

    @Test
    void topicQuestions_isRefusedOutsideTheTeam() {
        when(teams.members("topic-1")).thenReturn(java.util.Map.of());

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> handler.handle(
                        new QuestionQuery.GetTopicQuestionsQuery("topic-1",
                                com.joutio.theme.domain.model.Requester.player("stranger", true))))
                .isInstanceOf(com.joutio.theme.domain.exception.TopicProblems.TopicNotOwnerProblem.class);
    }

    private static com.joutio.theme.domain.model.Question question(String id, String creatorId) {
        return com.joutio.theme.domain.model.Question.builder().questionId(id).topicId("topic-1")
                .creatorId(creatorId).contents(java.util.Map.of())
                .status(com.joutio.theme.domain.model.QuestionStatus.PENDING)
                .createdAt(java.time.Instant.parse("2026-12-01T10:00:00Z")).build();
    }

    @Test
    void random_questions_forwards_difficulty_and_exclusions_preferences() {
        when(topics.findById("topic-1"))
                .thenReturn(
                        java.util.Optional.of(
                                com.joutio.theme.domain.model.Topic.builder()
                                        .topicId("topic-1")
                                        .status(com.joutio.theme.domain.model.TopicStatus.PUBLISHED)
                                        .build()));
        Set<Language> languages = Set.of(Language.FR);
        Set<QuestionDifficulty> difficulties = Set.of(QuestionDifficulty.HARD);
        Set<String> excluded = Set.of("question-1", "question-2");
        when(repository.findRandomApprovedByTopicId(
                        "topic-1", 7, languages, difficulties, excluded))
                .thenReturn(List.of());

        List<?> questions =
                handler.handle(
                        new QuestionQuery.GetRandomApprovedQuestionsQuery(
                                "topic-1", 7, languages, difficulties, excluded));

        assertThat(questions).isEmpty();
        verify(repository)
                .findRandomApprovedByTopicId("topic-1", 7, languages, difficulties, excluded);
    }

    @Test
    void language_coverage_counts_every_non_empty_language_combination() {
        when(repository.countApprovedByTopicAndLanguages("topic-1", Set.of(Language.FR)))
                .thenReturn(10);
        when(repository.countApprovedByTopicAndLanguages("topic-1", Set.of(Language.EN)))
                .thenReturn(8);
        when(repository.countApprovedByTopicAndLanguages(
                        "topic-1", Set.of(Language.FR, Language.EN)))
                .thenReturn(7);

        List<QuestionLanguageCoverage> coverage =
                handler.handle(new QuestionQuery.GetTopicLanguageCoverageQuery("topic-1"));

        assertThat(coverage)
                .containsExactlyInAnyOrder(
                        new QuestionLanguageCoverage(Set.of(Language.FR), 10),
                        new QuestionLanguageCoverage(Set.of(Language.EN), 8),
                        new QuestionLanguageCoverage(Set.of(Language.FR, Language.EN), 7));
    }
}
