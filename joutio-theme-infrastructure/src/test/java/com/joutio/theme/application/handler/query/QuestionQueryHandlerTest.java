package com.joutio.theme.application.handler.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionAnswers;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionText;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.port.out.QuestionReportCountRepositoryPort;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.Question;
import com.joutio.theme.domain.query.QuestionLanguageCoverage;
import com.joutio.theme.domain.query.QuestionQuery;
import com.joutio.theme.domain.query.Topic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class QuestionQueryHandlerTest {

    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");

    private final QuestionRepositoryPort questions = mock(QuestionRepositoryPort.class);
    private final TopicRepositoryPort topics = mock(TopicRepositoryPort.class);
    private final QuestionQueryHandler handler = new QuestionQueryHandler(questions, topics,
            mock(QuestionReportRepositoryPort.class), mock(QuestionReportCountRepositoryPort.class));

    @BeforeEach
    void publishedTopic() {
        when(topics.findById(TOPIC)).thenReturn(Optional.of(Topic.builder()
                .topicId(TOPIC)
                .status(TopicStatus.PUBLISHED)
                .build()));
    }

    @Test
    void draw_keepsOnlyQuestionsInEveryRequestedLanguage() {
        when(questions.findByTopicAndStatus(TOPIC, QuestionStatus.APPROVED)).thenReturn(List.of(
                question("fr-only", null, Language.FR),
                question("both", null, Language.FR, Language.EN)));

        List<Question> drawn = handler.handle(draw(5, Set.of(), Set.of(Language.FR, Language.EN)));

        assertThat(drawn).extracting(Question::questionId).containsExactly(new QuestionIdentifier("both"));
    }

    @Test
    void draw_prefersUnplayedThenTargetDifficultyThenUnknown() {
        when(questions.findByTopicAndStatus(TOPIC, QuestionStatus.APPROVED)).thenReturn(List.of(
                question("played", QuestionDifficulty.EASY, Language.FR),
                question("other", QuestionDifficulty.HARD, Language.FR),
                question("unknown", null, Language.FR),
                question("target", QuestionDifficulty.EASY, Language.FR)));

        List<Question> drawn = handler.handle(draw(4, Set.of(new QuestionIdentifier("played")), Set.of(Language.FR)));

        assertThat(drawn).extracting(question -> question.questionId().value())
                .containsExactly("target", "unknown", "other", "played");
    }

    @Test
    void draw_fromADraft_isRefused() {
        when(topics.findById(TOPIC)).thenReturn(Optional.of(Topic.builder()
                .topicId(TOPIC)
                .status(TopicStatus.DRAFT)
                .build()));

        assertThatThrownBy(() -> handler.handle(draw(1, Set.of(), Set.of(Language.FR))))
                .isInstanceOf(TopicProblems.TopicUnavailableProblem.class);
    }

    @Test
    void coverage_countsEachLanguageCombination() {
        when(questions.findByTopicAndStatus(TOPIC, QuestionStatus.APPROVED)).thenReturn(List.of(
                question("fr-only", null, Language.FR),
                question("both", null, Language.FR, Language.EN)));

        List<QuestionLanguageCoverage> coverage =
                handler.handle(new QuestionQuery.GetTopicLanguageCoverageQuery(TOPIC));

        assertThat(coverage).contains(
                new QuestionLanguageCoverage(Set.of(Language.FR), 2),
                new QuestionLanguageCoverage(Set.of(Language.EN), 1),
                new QuestionLanguageCoverage(Set.of(Language.FR, Language.EN), 1));
    }

    private static QuestionQuery.GetRandomApprovedQuestionsQuery draw(int count, Set<QuestionIdentifier> excluded,
                                                                       Set<Language> languages) {
        return new QuestionQuery.GetRandomApprovedQuestionsQuery(TOPIC, count, languages,
                Set.of(QuestionDifficulty.EASY), excluded);
    }

    private static Question question(String id, QuestionDifficulty difficulty, Language... languages) {
        QuestionAnswers answers = new QuestionAnswers(Map.of(
                QuestionChoice.A, "a",
                QuestionChoice.B, "b",
                QuestionChoice.C, "c",
                QuestionChoice.D, "d"));
        List<QuestionContent> contents = new ArrayList<>();
        for (Language language : languages) {
            contents.add(new QuestionContent(language, new QuestionText("?"), answers, null));
        }
        return Question.builder()
                .questionId(new QuestionIdentifier(id))
                .topicId(TOPIC)
                .contents(QuestionContents.of(contents))
                .status(QuestionStatus.APPROVED)
                .difficulty(difficulty)
                .build();
    }
}
