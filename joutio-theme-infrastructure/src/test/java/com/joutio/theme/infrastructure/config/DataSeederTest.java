package com.joutio.theme.infrastructure.config;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.application.port.out.QuestionRepositoryPort;
import com.joutio.theme.application.port.out.TopicRepositoryPort;
import com.joutio.theme.application.port.out.TopicSeedPolicyPort;
import com.joutio.theme.domain.command.QuestionCommand;
import com.joutio.theme.domain.command.TopicCommand;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.QuestionAnswers;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.QuestionText;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDescription;
import com.joutio.theme.domain.model.TopicName;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTitles;
import com.joutio.theme.domain.query.Question;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.infrastructure.config.seed.QuestionSeedDefinition;
import com.joutio.theme.infrastructure.config.seed.SeedDataLoader;
import com.joutio.theme.infrastructure.config.seed.TopicSeedDefinition;
import com.joutio.theme.infrastructure.properties.AppProperties;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.axonframework.commandhandling.distributed.CommandDispatchException;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.modelling.command.AggregateStreamCreationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DataSeederTest {

    private static final TopicNames NAMES = new TopicNames(Map.of(Language.FR, new TopicName("Nom")));

    @Mock private CommandGateway commands;
    @Mock private TopicRepositoryPort topics;
    @Mock private QuestionRepositoryPort questions;
    @Mock private TopicSeedPolicyPort seedPolicy;
    @Mock private SeedDataLoader seedDataLoader;

    private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
    private final List<Object> sent = new ArrayList<>();
    /** Réponse du gateway à une commande : succès par défaut. */
    private Function<Object, CompletableFuture<Object>> answer = _ -> CompletableFuture.completedFuture(null);

    @BeforeEach
    void setUp() {
        when(commands.send(any())).thenAnswer(invocation -> {
            Object command = invocation.getArgument(0);
            sent.add(command);
            return answer.apply(command);
        });
    }

    private DataSeeder seeder(boolean enabled) {
        return new DataSeeder(seedPolicy, commands, topics, questions, seedDataLoader, meterRegistry,
                new AppProperties(new AppProperties.SeedData(enabled, "ignored", "", AppProperties.Pacing.NONE)));
    }

    @Test
    void doesNothingWhenDisabled() {
        seeder(false).run();

        verifyNoInteractions(commands, topics, questions, seedDataLoader);
    }

    @Test
    void createsMissingOfficialTopicQuestionsAndPublishes() {
        when(seedDataLoader.loadAll()).thenReturn(List.of(definition("topic-new", "Q1 ?", "Q2 ?")));
        when(topics.findById(new TopicIdentifier("topic-new"))).thenReturn(Optional.empty(), Optional.of(topic("topic-new", TopicStatus.DRAFT, true)));
        when(questions.findByTopic(new TopicIdentifier("topic-new"))).thenReturn(List.of())
                .thenReturn(List.of(question("q-1", "Q1 ?", QuestionStatus.APPROVED),
                        question("q-2", "Q2 ?", QuestionStatus.APPROVED)));

        seeder(true).run();

        TopicCommand.CreateTopicCommand create = only(TopicCommand.CreateTopicCommand.class);
        assertThat(create.official()).isTrue();
        assertThat(create.requesterId()).isEqualTo(PlayerIdentifier.system());
        assertThat(create.descriptions().in(Language.FR)).isEqualTo(new TopicDescription("Description"));
        assertThat(sentOf(QuestionCommand.CreateQuestionCommand.class)).hasSize(2);
        assertThat(sentOf(QuestionCommand.ApproveQuestionCommand.class)).hasSize(2);
        assertThat(only(TopicCommand.PublishTopicCommand.class).topicId()).isEqualTo(new TopicIdentifier("topic-new"));
    }

    @Test
    void marksAnExistingTopicOfficial() {
        when(seedDataLoader.loadAll()).thenReturn(List.of(definition("topic-published", "Q1 ?")));
        when(topics.findById(new TopicIdentifier("topic-published")))
                .thenReturn(Optional.of(topic("topic-published", TopicStatus.PUBLISHED, false)));
        when(questions.findByTopic(new TopicIdentifier("topic-published")))
                .thenReturn(List.of(question("q-1", "Q1 ?", QuestionStatus.APPROVED)));

        seeder(true).run();

        assertThat(only(TopicCommand.UpdateTopicOfficialCommand.class).official()).isTrue();
    }

    @Test
    void skipsAlreadyPublishedTopicWhenSeedIsFullyApplied() {
        when(seedDataLoader.loadAll()).thenReturn(List.of(definition("topic-published", "Q1 ?")));
        when(topics.findById(new TopicIdentifier("topic-published")))
                .thenReturn(Optional.of(topic("topic-published", TopicStatus.PUBLISHED, true)));
        when(questions.findByTopic(new TopicIdentifier("topic-published")))
                .thenReturn(List.of(question("q-1", "Q1 ?", QuestionStatus.APPROVED)));

        seeder(true).run();

        assertThat(sent).isEmpty();
        assertThat(seedOutcomeCount("skipped")).isEqualTo(1.0);
    }

    @Test
    void addsMissingQuestionsToPublishedTopicWithoutRepublishing() {
        when(seedDataLoader.loadAll()).thenReturn(List.of(definition("topic-published", "Q1 ?", "Q2 ?")));
        when(topics.findById(new TopicIdentifier("topic-published")))
                .thenReturn(Optional.of(topic("topic-published", TopicStatus.PUBLISHED, true)));
        when(questions.findByTopic(new TopicIdentifier("topic-published")))
                .thenReturn(List.of(question("q-1", "Q1 ?", QuestionStatus.APPROVED)));

        seeder(true).run();

        assertThat(sentOf(QuestionCommand.CreateQuestionCommand.class)).hasSize(1);
        assertThat(sentOf(QuestionCommand.ApproveQuestionCommand.class)).hasSize(1);
        assertThat(sentOf(TopicCommand.PublishTopicCommand.class)).isEmpty();
        assertThat(seedOutcomeCount("repaired")).isEqualTo(1.0);
    }

    @Test
    void addsMissingTranslationsByUpdatingTheContent() {
        QuestionContents contents = contents("Q1 ?")
                .with(new QuestionContent(Language.EN, new QuestionText("Q1?"), answers(), null));
        when(seedDataLoader.loadAll()).thenReturn(List.of(definitionWith("topic-published",
                List.of(new QuestionSeedDefinition(contents, QuestionChoice.A, null, null)))));
        when(topics.findById(new TopicIdentifier("topic-published")))
                .thenReturn(Optional.of(topic("topic-published", TopicStatus.PUBLISHED, true)));
        when(questions.findByTopic(new TopicIdentifier("topic-published")))
                .thenReturn(List.of(question("q-1", "Q1 ?", QuestionStatus.APPROVED)));

        seeder(true).run();

        QuestionCommand.UpdateQuestionContentCommand update =
                only(QuestionCommand.UpdateQuestionContentCommand.class);
        assertThat(update.content().language()).isEqualTo(Language.EN);
    }

    @Test
    void appliesSeedDifficultyOnCreation() {
        when(seedDataLoader.loadAll()).thenReturn(List.of(definitionWith("topic-new",
                List.of(seedQuestion("Q1 ?", null, QuestionDifficulty.EASY)))));
        when(topics.findById(new TopicIdentifier("topic-new"))).thenReturn(Optional.empty(), Optional.of(topic("topic-new", TopicStatus.DRAFT, true)));
        when(questions.findByTopic(new TopicIdentifier("topic-new"))).thenReturn(List.of())
                .thenReturn(List.of(question("q-1", "Q1 ?", QuestionStatus.APPROVED)));

        seeder(true).run();

        assertThat(only(QuestionCommand.UpdateQuestionDifficultyCommand.class).difficulty())
                .isEqualTo(QuestionDifficulty.EASY);
    }

    @Test
    void initializesDifficultyOnlyWhenQuestionHasNoneYet() {
        when(seedDataLoader.loadAll()).thenReturn(List.of(definitionWith("topic-draft",
                List.of(seedQuestion("Q1 ?", null, QuestionDifficulty.EASY),
                        seedQuestion("Q2 ?", null, QuestionDifficulty.HARD)))));
        when(topics.findById(new TopicIdentifier("topic-draft"))).thenReturn(Optional.of(topic("topic-draft", TopicStatus.DRAFT, true)));
        when(questions.findByTopic(new TopicIdentifier("topic-draft"))).thenReturn(List.of(
                question("q-1", "Q1 ?", null, QuestionStatus.APPROVED, null),
                question("q-2", "Q2 ?", null, QuestionStatus.APPROVED, QuestionDifficulty.MEDIUM)));

        seeder(true).run();

        QuestionCommand.UpdateQuestionDifficultyCommand difficulty =
                only(QuestionCommand.UpdateQuestionDifficultyCommand.class);
        assertThat(difficulty.questionId()).isEqualTo(new QuestionIdentifier("q-1"));
        assertThat(difficulty.difficulty()).isEqualTo(QuestionDifficulty.EASY);
    }

    @Test
    void repairsDraftTopicByCreatingMissingAndApprovingPendingQuestions() {
        when(seedDataLoader.loadAll()).thenReturn(List.of(definition("topic-draft", "Q1 ?", "Q2 ?", "Q3 ?")));
        when(topics.findById(new TopicIdentifier("topic-draft"))).thenReturn(Optional.of(topic("topic-draft", TopicStatus.DRAFT, true)));
        when(questions.findByTopic(new TopicIdentifier("topic-draft")))
                .thenReturn(List.of(question("q-1", "Q1 ?", QuestionStatus.APPROVED),
                        question("q-2", "Q2 ?", QuestionStatus.PENDING)))
                .thenReturn(List.of(question("q-1", "Q1 ?", QuestionStatus.APPROVED),
                        question("q-2", "Q2 ?", QuestionStatus.APPROVED),
                        question("q-3", "Q3 ?", QuestionStatus.APPROVED)));

        seeder(true).run();

        assertThat(sentOf(QuestionCommand.CreateQuestionCommand.class)).hasSize(1);
        assertThat(sentOf(QuestionCommand.ApproveQuestionCommand.class))
                .extracting(QuestionCommand.ApproveQuestionCommand::questionId)
                .hasSize(2).contains(new QuestionIdentifier("q-2")).doesNotContain(new QuestionIdentifier("q-1"));
        assertThat(only(TopicCommand.PublishTopicCommand.class).topicId()).isEqualTo(new TopicIdentifier("topic-draft"));
    }

    @Test
    void repairsDraftTopicWithDuplicateQuestionTexts() {
        String text = "Quel est ce pays ?";
        when(seedDataLoader.loadAll()).thenReturn(List.of(definitionWith("topic-flags", List.of(
                seedQuestion(text, "https://example.com/flag-1.png", null),
                seedQuestion(text, "https://example.com/flag-2.png", null),
                seedQuestion(text, "https://example.com/flag-3.png", null)))));
        when(topics.findById(new TopicIdentifier("topic-flags"))).thenReturn(Optional.of(topic("topic-flags", TopicStatus.DRAFT, true)));
        when(questions.findByTopic(new TopicIdentifier("topic-flags")))
                .thenReturn(List.of(
                        question("q-1", text, "https://example.com/flag-1.png", QuestionStatus.APPROVED, null),
                        question("q-2", text, "https://example.com/flag-2.png", QuestionStatus.PENDING, null)))
                .thenReturn(List.of(
                        question("q-1", text, "https://example.com/flag-1.png", QuestionStatus.APPROVED, null),
                        question("q-2", text, "https://example.com/flag-2.png", QuestionStatus.APPROVED, null),
                        question("q-3", text, "https://example.com/flag-3.png", QuestionStatus.APPROVED, null)));

        seeder(true).run();

        assertThat(only(QuestionCommand.CreateQuestionCommand.class).imageUrl())
                .isEqualTo(new MediaUrl("https://example.com/flag-3.png"));
        assertThat(sentOf(QuestionCommand.ApproveQuestionCommand.class))
                .extracting(QuestionCommand.ApproveQuestionCommand::questionId)
                .contains(new QuestionIdentifier("q-2")).doesNotContain(new QuestionIdentifier("q-1"));
        assertThat(sentOf(TopicCommand.PublishTopicCommand.class)).hasSize(1);
    }

    @Test
    void toleratesAggregateStreamCreationExceptionOnTopicCreation() {
        when(seedDataLoader.loadAll()).thenReturn(List.of(definition("topic-lag", "Q1 ?")));
        answer = command -> command instanceof TopicCommand.CreateTopicCommand
                ? CompletableFuture.failedFuture(new AggregateStreamCreationException("topic-lag"))
                : CompletableFuture.completedFuture(null);
        when(topics.findById(new TopicIdentifier("topic-lag"))).thenReturn(Optional.empty(), Optional.of(topic("topic-lag", TopicStatus.DRAFT, true)));
        when(questions.findByTopic(new TopicIdentifier("topic-lag"))).thenReturn(List.of())
                .thenReturn(List.of(question("q-1", "Q1 ?", QuestionStatus.APPROVED)));

        seeder(true).run();

        assertThat(sentOf(TopicCommand.PublishTopicCommand.class)).hasSize(1);
    }

    @Test
    void retriesTopicOnTransientDispatchFailure() {
        when(seedDataLoader.loadAll()).thenReturn(List.of(definition("topic-retry", "Q1 ?")));
        int[] attempts = {0};
        answer = command -> command instanceof TopicCommand.CreateTopicCommand && attempts[0]++ == 0
                ? CompletableFuture.failedFuture(new CommandDispatchException("connection refused"))
                : CompletableFuture.completedFuture(null);
        when(topics.findById(new TopicIdentifier("topic-retry"))).thenReturn(Optional.empty(), Optional.empty(), Optional.of(topic("topic-retry", TopicStatus.DRAFT, true)));
        when(questions.findByTopic(new TopicIdentifier("topic-retry"))).thenReturn(List.of())
                .thenReturn(List.of(question("q-1", "Q1 ?", QuestionStatus.APPROVED)));

        seeder(true).run();

        assertThat(sentOf(TopicCommand.CreateTopicCommand.class)).hasSize(2);
        assertThat(sentOf(TopicCommand.PublishTopicCommand.class)).hasSize(1);
        assertThat(seedOutcomeCount("created")).isEqualTo(1.0);
        assertThat(seedOutcomeCount("failed")).isZero();
        assertThat(meterRegistry.get("joutio.theme.seed.retries").counter().count()).isEqualTo(1.0);
    }

    @Test
    void isolatesFailureBetweenTopics() {
        when(seedDataLoader.loadAll()).thenReturn(List.of(definition("topic-1", "Q1 ?"), definition("topic-2", "Q2 ?")));
        answer = command -> command instanceof TopicCommand.CreateTopicCommand create
                && create.topicId().value().equals("topic-1")
                ? CompletableFuture.failedFuture(new RuntimeException("boom"))
                : CompletableFuture.completedFuture(null);
        when(topics.findById(new TopicIdentifier("topic-2"))).thenReturn(Optional.empty(), Optional.of(topic("topic-2", TopicStatus.DRAFT, true)));
        when(questions.findByTopic(new TopicIdentifier("topic-2"))).thenReturn(List.of())
                .thenReturn(List.of(question("q-2", "Q2 ?", QuestionStatus.APPROVED)));

        seeder(true).run();

        assertThat(sentOf(TopicCommand.PublishTopicCommand.class))
                .extracting(TopicCommand.PublishTopicCommand::topicId).containsExactly(new TopicIdentifier("topic-2"));
        assertThat(seedOutcomeCount("failed")).isEqualTo(1.0);
        verify(seedPolicy, org.mockito.Mockito.atLeastOnce()).isLocked(any());
    }

    private <T> List<T> sentOf(Class<T> type) {
        return sent.stream().filter(type::isInstance).map(type::cast).toList();
    }

    private <T> T only(Class<T> type) {
        List<T> commands = sentOf(type);
        assertThat(commands).hasSize(1);
        return commands.getFirst();
    }

    private double seedOutcomeCount(String outcome) {
        return meterRegistry.get("joutio.theme.seed.topics").tag("outcome", outcome).counter().count();
    }

    private static TopicSeedDefinition definition(String topicId, String... texts) {
        return definitionWith(topicId, List.of(texts).stream().map(text -> seedQuestion(text, null, null)).toList());
    }

    private static TopicSeedDefinition definitionWith(String topicId, List<QuestionSeedDefinition> questions) {
        return new TopicSeedDefinition(topicId, NAMES, new TopicDescription("Description"), TopicCategory.GENERAL,
                null, null, TopicTitles.NONE, questions);
    }

    private static QuestionSeedDefinition seedQuestion(String text, String imageUrl, QuestionDifficulty difficulty) {
        return new QuestionSeedDefinition(contents(text), QuestionChoice.A, mediaUrl(imageUrl), difficulty);
    }

    private static QuestionAnswers answers() {
        return new QuestionAnswers(Map.of(
                QuestionChoice.A, "a",
                QuestionChoice.B, "b",
                QuestionChoice.C, "c",
                QuestionChoice.D, "d"));
    }

    private static QuestionContents contents(String text) {
        return QuestionContents.of(List.of(new QuestionContent(Language.FR, new QuestionText(text), answers(), null)));
    }

    private static MediaUrl mediaUrl(String url) {
        if (url == null) {
            return null;
        }
        return new MediaUrl(url);
    }

    private static Topic topic(String topicId, TopicStatus status, boolean official) {
        return Topic.builder()
                .topicId(new TopicIdentifier(topicId))
                .names(NAMES)
                .category(TopicCategory.GENERAL)
                .status(status)
                .official(official)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    private static Question question(String questionId, String text, QuestionStatus status) {
        return question(questionId, text, null, status, null);
    }

    private static Question question(String questionId, String text, String imageUrl, QuestionStatus status,
                                     QuestionDifficulty difficulty) {
        return Question.builder()
                .questionId(new QuestionIdentifier(questionId))
                .topicId(new TopicIdentifier("topic"))
                .contents(contents(text))
                .imageUrl(mediaUrl(imageUrl))
                .correctAnswer(QuestionChoice.A)
                .status(status)
                .difficulty(difficulty)
                .createdAt(Instant.now())
                .build();
    }
}
