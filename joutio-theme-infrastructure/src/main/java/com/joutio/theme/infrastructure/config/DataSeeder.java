package com.joutio.theme.infrastructure.config;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.command.QuestionCommand;
import com.joutio.theme.domain.command.TopicCommand;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.port.out.TopicSeedPolicyPort;
import org.axonframework.commandhandling.gateway.CommandGateway;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.query.Question;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.infrastructure.config.seed.QuestionIdentity;
import com.joutio.theme.infrastructure.config.seed.QuestionSeedDefinition;
import com.joutio.theme.infrastructure.config.seed.SeedDataLoader;
import com.joutio.theme.infrastructure.config.seed.SeedPacer;
import com.joutio.theme.infrastructure.config.seed.TopicSeedDefinition;
import com.joutio.theme.infrastructure.properties.AppProperties;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import org.axonframework.commandhandling.distributed.CommandDispatchException;
import org.axonframework.modelling.command.AggregateStreamCreationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;

import java.net.ConnectException;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionException;

/**
 * DataSeeder - Initialise les topics et questions depuis les fichiers YAML ({@code
 * app.seed-data.location}) au demarrage.
 *
 * <p>Injecte uniquement des use cases (ports entrants) afin de respecter l'architecture hexagonale
 * du module.
 *
 * <p>Comportement : - un fichier YAML invalide est ignore par {@link SeedDataLoader} sans bloquer
 * les autres ; - un theme absent est cree puis publie ; - un theme deja publie est complete :
 * questions manquantes creees et approuvees, traductions et difficultes initiales manquantes
 * ajoutees (jamais de modification des questions existantes) ; - un theme en DRAFT est repare
 * (questions manquantes creees, questions non approuvees approuvees puis publication) ; - la
 * difficulte du seed n'est posee que si la question n'a pas encore de difficulte calculee (le
 * calcul sur les reponses reelles reste maitre) ; - un echec sur un theme est isole et n'empeche
 * pas le seeding des suivants.
 *
 * <p>Le seeding demarre apres {@link ApplicationReadyEvent}, dans un thread dedie : le readiness de
 * l'application n'attend pas la fin du seed (indispensable quand le catalogue est volumineux, sinon
 * les probes Kubernetes tuent le pod en plein seed).
 *
 * <p>Cadence ({@code app.seed-data.pacing.*}, {@link SeedPacer}) : délai de démarrage, pause après
 * chaque question proportionnelle au temps de ses commandes et pause entre thèmes traités — un
 * seed complet après reset étale sa charge au lieu de saturer le cluster.
 *
 * <p>Active uniquement si app.seed-data.enabled=true.
 */
@Component
public class DataSeeder {

    private static final Logger logger = LoggerFactory.getLogger(DataSeeder.class);

    private static final int APPROVAL_WAIT_TIMEOUT_MS = 60_000;
    // Chaque sondage recharge toutes les questions du thème : intervalle large pour ne pas
    // concurrencer la projection qu'on attend.
    private static final int APPROVAL_POLL_INTERVAL_MS = 500;
    private static final int TOPIC_POLL_INTERVAL_MS = 150;
    private static final int TOPIC_READ_TIMEOUT_MS = 10_000;
    private static final int SEED_MAX_ATTEMPTS = 4;
    private static final long SEED_RETRY_DELAY_INCREMENT_MS = 2_000;

    private final TopicSeedPolicyPort seedPolicy;
    private final CommandGateway commands;
    private final TopicRepositoryPort topics;
    private final QuestionRepositoryPort questions;
    private final SeedDataLoader seedDataLoader;
    private final boolean seedDataEnabled;
    private final SeedPacer pacer;
    private final Counter createdTopicsCounter;
    private final Counter repairedTopicsCounter;
    private final Counter skippedTopicsCounter;
    private final Counter failedTopicsCounter;
    private final Counter retriesCounter;

    public DataSeeder(
            TopicSeedPolicyPort seedPolicy,
            CommandGateway commands,
            TopicRepositoryPort topics,
            QuestionRepositoryPort questions,
            SeedDataLoader seedDataLoader,
            MeterRegistry meterRegistry,
            AppProperties properties) {
        this.seedPolicy = seedPolicy;
        this.commands = commands;
        this.topics = topics;
        this.questions = questions;
        this.seedDataLoader = seedDataLoader;
        this.seedDataEnabled = properties.seedData().enabled();
        this.pacer = new SeedPacer(properties.seedData().pacing(), meterRegistry);
        this.createdTopicsCounter = seedOutcomeCounter(meterRegistry, "created");
        this.repairedTopicsCounter = seedOutcomeCounter(meterRegistry, "repaired");
        this.skippedTopicsCounter = seedOutcomeCounter(meterRegistry, "skipped");
        this.failedTopicsCounter = seedOutcomeCounter(meterRegistry, "failed");
        this.retriesCounter =
                Counter.builder("joutio.theme.seed.retries")
                        .description(
                                "Tentatives supplementaires du seeder apres un echec transitoire")
                        .register(meterRegistry);
    }

    private static Counter seedOutcomeCounter(MeterRegistry meterRegistry, String outcome) {
        return Counter.builder("joutio.theme.seed.topics")
                .description("Themes traites par le seeder, par resultat")
                .tag("outcome", outcome)
                .register(meterRegistry);
    }

    /**
     * Lance le seeding en arriere-plan une fois l'application prete : le readiness n'est pas bloque
     * par la duree du seed.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        if (!seedDataEnabled) {
            return;
        }
        Thread.ofVirtual().name("theme-data-seeder").start(this::run);
    }

    public void run() {
        if (!seedDataEnabled) {
            logger.info("Data seeding is disabled (app.seed-data.enabled=false)");
            return;
        }

        pacer.beforeStart();
        logger.info("=== Starting Theme Data Seeding ===");
        long startedAt = System.currentTimeMillis();
        List<TopicSeedDefinition> definitions = seedDataLoader.loadAll();
        int index = 0;

        int created = 0;
        int repaired = 0;
        int skipped = 0;
        int failed = 0;

        for (TopicSeedDefinition definition : definitions) {
            index++;
            long topicStartedAt = System.currentTimeMillis();
            try {
                TopicSeedOutcome outcome = seedTopicWithRetry(definition);
                if (outcome != TopicSeedOutcome.SKIPPED) {
                    logger.info(
                            "Seed progress {}/{}: topic {} {} in {} ms",
                            index,
                            definitions.size(),
                            definition.topicId(),
                            outcome.name().toLowerCase(java.util.Locale.ROOT),
                            System.currentTimeMillis() - topicStartedAt);
                    pacer.afterTopic();
                }
                switch (outcome) {
                    case CREATED -> {
                        created++;
                        createdTopicsCounter.increment();
                    }
                    case REPAIRED -> {
                        repaired++;
                        repairedTopicsCounter.increment();
                    }
                    case SKIPPED -> {
                        skipped++;
                        skippedTopicsCounter.increment();
                    }
                }
            } catch (Exception e) {
                failed++;
                failedTopicsCounter.increment();
                logger.error(
                        "Failed to seed topic {} ({})",
                        definition.topicId(),
                        definition.displayName(),
                        e);
            }
        }

        logger.info(
                "=== Theme Data Seeding Completed: {} created, {} repaired, {} skipped, {} failed"
                        + " in {} ms ===",
                created,
                repaired,
                skipped,
                failed,
                System.currentTimeMillis() - startedAt);
    }

    /**
     * Rejoue le seeding du theme lorsque l'echec est transitoire (instance Axon indisponible
     * pendant un rollout, connexion refusee) : le seeding est idempotent, un nouvel essai reprend
     * les questions manquantes sans doublon.
     */
    private TopicSeedOutcome seedTopicWithRetry(TopicSeedDefinition definition) {
        for (int attempt = 1; ; attempt++) {
            try {
                return seedTopic(definition);
            } catch (RuntimeException e) {
                if (attempt >= SEED_MAX_ATTEMPTS || !isTransientFailure(e)) {
                    throw e;
                }
                retriesCounter.increment();
                long delayMs = SEED_RETRY_DELAY_INCREMENT_MS * attempt;
                logger.warn(
                        "Transient failure while seeding topic {} ({}) - attempt {}/{}, retrying in"
                                + " {} ms: {}",
                        definition.topicId(),
                        definition.displayName(),
                        attempt,
                        SEED_MAX_ATTEMPTS,
                        delayMs,
                        e.getMessage());
                sleep(delayMs);
            }
        }
    }

    private boolean isTransientFailure(Throwable throwable) {
        return hasCause(throwable, CommandDispatchException.class)
                || hasCause(throwable, ResourceAccessException.class)
                || hasCause(throwable, ConnectException.class);
    }

    private TopicSeedOutcome seedTopic(TopicSeedDefinition definition) {
        TopicIdentifier topicId = new TopicIdentifier(definition.topicId());
        if (seedPolicy.isLocked(topicId)) return TopicSeedOutcome.SKIPPED;
        boolean createdTopic = false;

        if (topics.findById(topicId).isEmpty()) {
            try {
                // Les sujets du seed sont éditoriaux : badge « Officiel » dès la création.
                send(new TopicCommand.CreateTopicCommand(
                        topicId,
                        Requester.system(),
                        definition.names(),
                        definition.description() == null ? Map.of() : Map.of(Language.FR, definition.description()),
                        definition.category(),
                        definition.imageUrl(),
                        definition.pictogramUrl(),
                        titles(definition),
                        true,
                        Instant.now()));
                createdTopic = true;
                logger.info("Created topic '{}' ({})", definition.displayName(), topicId);
            } catch (CompletionException e) {
                if (!isAggregateAlreadyExists(e)) {
                    throw e;
                }
                logger.info(
                        "Topic {} already exists in the event store (projection lag), repairing",
                        topicId);
            }
        }

        Topic topic = awaitTopic(topicId);
        if (!topic.official()) {
            send(new TopicCommand.UpdateTopicOfficialCommand(topicId, Requester.system(), true, Instant.now()));
        }
        if (topic.closed()) {
            logger.warn("Topic {} is closed, skipping", topicId);
            return TopicSeedOutcome.SKIPPED;
        }

        Map<QuestionIdentity, Question> existingByIdentity = findQuestionsByIdentity(topicId);

        if (topic.status() == TopicStatus.PUBLISHED) {
            int createdQuestions = 0;
            int translationsAdded = 0;
            int difficultiesInitialized = 0;
            for (QuestionSeedDefinition question : definition.questions()) {
                long questionStartedAt = System.nanoTime();
                Question existing = existingByIdentity.get(QuestionIdentity.of(question));
                if (existing == null) {
                    if (createQuestion(topicId, question) != null) {
                        createdQuestions++;
                    }
                } else {
                    translationsAdded += addMissingTranslations(existing, question);
                    difficultiesInitialized += initializeMissingDifficulty(existing, question);
                }
                pacer.afterQuestion(Duration.ofNanos(System.nanoTime() - questionStartedAt));
            }
            logger.info(
                    "Topic {} is already published ({} question(s) added, {} translation(s) added, "
                            + "{} difficulty(ies) initialized)",
                    topicId,
                    createdQuestions,
                    translationsAdded,
                    difficultiesInitialized);
            return createdQuestions > 0 || translationsAdded > 0 || difficultiesInitialized > 0
                    ? TopicSeedOutcome.REPAIRED
                    : TopicSeedOutcome.SKIPPED;
        }

        int createdQuestions = 0;
        int approvedQuestions = 0;
        int translationsAdded = 0;
        int difficultiesInitialized = 0;

        for (QuestionSeedDefinition question : definition.questions()) {
            long questionStartedAt = System.nanoTime();
            Question existing = existingByIdentity.remove(QuestionIdentity.of(question));
            if (existing == null) {
                QuestionIdentifier questionId = createQuestion(topicId, question);
                if (questionId != null) {
                    createdQuestions++;
                }
            } else {
                if (existing.status() != QuestionStatus.APPROVED) {
                    approveQuestion(existing.questionId());
                    approvedQuestions++;
                }
                translationsAdded += addMissingTranslations(existing, question);
                difficultiesInitialized += initializeMissingDifficulty(existing, question);
            }
            pacer.afterQuestion(Duration.ofNanos(System.nanoTime() - questionStartedAt));
        }

        awaitApprovedQuestions(topicId, definition.questions().size());

        Topic refreshed = awaitTopic(topicId);
        if (refreshed.status() == TopicStatus.DRAFT) {
            try {
                send(new TopicCommand.PublishTopicCommand(topicId, Requester.system(), Instant.now()));
            } catch (CompletionException e) {
                if (!isTopicNotInDraft(e)) {
                    throw e;
                }
            }
        }

        logger.info(
                "Seeded topic '{}' ({}): {} question(s) created, {} question(s) approved, "
                        + "{} translation(s) added, {} difficulty(ies) initialized",
                definition.displayName(),
                topicId,
                createdQuestions,
                approvedQuestions,
                translationsAdded,
                difficultiesInitialized);

        if (createdTopic) {
            return TopicSeedOutcome.CREATED;
        }
        return createdQuestions > 0
                        || approvedQuestions > 0
                        || translationsAdded > 0
                        || difficultiesInitialized > 0
                ? TopicSeedOutcome.REPAIRED
                : TopicSeedOutcome.SKIPPED;
    }

    private QuestionIdentifier createQuestion(TopicIdentifier topicId, QuestionSeedDefinition question) {
        QuestionIdentifier questionId = new QuestionIdentifier(UUID.randomUUID().toString());
        try {
            send(new QuestionCommand.CreateQuestionCommand(
                    questionId,
                    Requester.system(),
                    topicId,
                    question.contents(),
                    question.correctAnswer(),
                    question.imageUrl(),
                    Instant.now()));
        } catch (CompletionException e) {
            if (!isAggregateAlreadyExists(e)) {
                throw e;
            }
            return null;
        }

        approveQuestion(questionId);
        applySeedDifficulty(questionId, question);
        return questionId;
    }

    /** Pose la difficulté initiale du seed sur une question fraîchement créée. */
    private void applySeedDifficulty(QuestionIdentifier questionId, QuestionSeedDefinition question) {
        if (question.difficulty() == null) {
            return;
        }
        send(new QuestionCommand.UpdateQuestionDifficultyCommand(questionId, question.difficulty(), Instant.now()));
    }

    /**
     * Initialise la difficulté d'une question existante uniquement si elle n'a pas encore été
     * calculée : le seed ne remplace jamais une classification issue des réponses réelles.
     */
    private int initializeMissingDifficulty(Question existing, QuestionSeedDefinition question) {
        if (existing.difficulty() != null || question.difficulty() == null) {
            return 0;
        }
        send(new QuestionCommand.UpdateQuestionDifficultyCommand(
                existing.questionId(),
                question.difficulty(),
                Instant.now()));
        return 1;
    }

    private int addMissingTranslations(Question existing, QuestionSeedDefinition question) {
        Map<Language, QuestionContent> missing = new EnumMap<>(Language.class);
        for (Map.Entry<Language, QuestionContent> content : question.contents().entrySet()) {
            if (!existing.contents().containsKey(content.getKey())) {
                missing.put(content.getKey(), content.getValue());
            }
        }
        if (missing.isEmpty()) {
            return 0;
        }

        for (QuestionContent content : missing.values()) {
            send(new QuestionCommand.UpdateQuestionContentCommand(
                    existing.questionId(),
                    Requester.system(),
                    content,
                    Instant.now()));
        }
        return missing.size();
    }

    private void approveQuestion(QuestionIdentifier questionId) {
        try {
            send(new QuestionCommand.ApproveQuestionCommand(questionId, Requester.system(), Instant.now()));
        } catch (CompletionException e) {
            if (!isAlreadyApproved(e)) {
                throw e;
            }
        }
    }

    /**
     * Charge les questions du theme (read-model) indexees par identite (texte, imageUrl) : cle
     * stable de reparation, les identifiants de questions etant aleatoires. Les textes peuvent etre
     * dupliques (questions visuelles), la paire (texte, imageUrl) est unique.
     */
    private Map<QuestionIdentity, Question> findQuestionsByIdentity(TopicIdentifier topicId) {
        Map<QuestionIdentity, Question> byIdentity = new HashMap<>();
        questions
                .findByTopic(topicId)
                .forEach(
                        question ->
                                byIdentity.putIfAbsent(QuestionIdentity.of(question), question));
        return byIdentity;
    }

    private Topic awaitTopic(TopicIdentifier topicId) {
        long deadlineMs = System.currentTimeMillis() + TOPIC_READ_TIMEOUT_MS;

        while (System.currentTimeMillis() < deadlineMs) {
            Optional<Topic> topic = topics.findById(topicId);
            if (topic.isPresent()) {
                return topic.get();
            }
            sleep(TOPIC_POLL_INTERVAL_MS);
        }

        throw new IllegalStateException(
                "Timeout while waiting for topic " + topicId + " projection");
    }

    /**
     * Attend que le read model contienne {@code expectedApprovedCount} questions approuvées : leur statut est la
     * source de vérité de la publication.
     */
    private void awaitApprovedQuestions(TopicIdentifier topicId, int expectedApprovedCount) {
        long deadlineMs = System.currentTimeMillis() + APPROVAL_WAIT_TIMEOUT_MS;

        while (System.currentTimeMillis() < deadlineMs) {
            long approvedCount =
                    questions.findByTopic(topicId).stream()
                            .filter(question -> question.status() == QuestionStatus.APPROVED)
                            .count();

            if (approvedCount >= expectedApprovedCount) {
                return;
            }

            sleep(APPROVAL_POLL_INTERVAL_MS);
        }

        throw new IllegalStateException(
                "Timeout while waiting "
                        + expectedApprovedCount
                        + " approved questions for topic "
                        + topicId);
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for projections sync", e);
        }
    }

    private boolean isAggregateAlreadyExists(Throwable throwable) {
        return hasCause(throwable, AggregateStreamCreationException.class);
    }

    private boolean isAlreadyApproved(Throwable throwable) {
        return hasCause(throwable, QuestionProblems.QuestionAlreadyApprovedProblem.class);
    }

    private boolean isTopicNotInDraft(Throwable throwable) {
        return hasCause(throwable, TopicProblems.TopicNotInDraftProblem.class);
    }


    private boolean hasCause(Throwable throwable, Class<? extends Throwable> type) {
        Throwable cause = throwable;
        while (cause != null) {
            if (type.isInstance(cause)) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private enum TopicSeedOutcome {
        CREATED,
        REPAIRED,
        SKIPPED
    }

    /** Les titres du seed, langue par langue (vide sans titres). */
    private static Map<Language, Map<String, String>> titles(TopicSeedDefinition definition) {
        if (definition.titles() == null) {
            return Map.of();
        }
        return definition.titles();
    }

    /** Envoie la commande et attend son résultat ; un refus remonte en {@link CompletionException}. */
    private void send(Object command) {
        commands.send(command).join();
    }
}
