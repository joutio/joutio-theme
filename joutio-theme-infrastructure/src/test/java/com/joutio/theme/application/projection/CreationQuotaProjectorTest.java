package com.joutio.theme.application.projection;

import com.joutio.identity.domain.event.UserEvent;
import com.joutio.identity.domain.identifier.AccountDeletionIdentifier;
import com.joutio.identity.domain.identifier.UserIdentifier;
import com.joutio.theme.application.port.out.CreationQuotaRepositoryPort;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.TopicStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** La mini-projection côté commande des plafonds : chaque fait recopié par son identifiant, rejouable sans dérive. */
class CreationQuotaProjectorTest {

    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");
    private static final PlayerIdentifier CREATOR = new PlayerIdentifier("creator");
    private static final PlayerIdentifier WRITER = new PlayerIdentifier("writer");
    private static final UserIdentifier CREATOR_USER = new UserIdentifier("creator");
    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");
    private static final QuestionIdentifier QUESTION = new QuestionIdentifier("question-1");

    private final InMemoryQuota quota = new InMemoryQuota();
    private final CreationQuotaProjector projector = new CreationQuotaProjector(quota);

    @Test
    void topicFacts_followItsStatus_andAReplayGivesTheSameState() {
        Runnable history = () -> {
            projector.on(created());
            projector.on(new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW));
        };
        history.run();
        Map<TopicIdentifier, TopicStatus> once = Map.copyOf(quota.topicStatuses);
        history.run();

        assertEquals(Map.of(TOPIC, TopicStatus.PUBLISHED), once);
        assertEquals(once, quota.topicStatuses);
    }

    @Test
    void aClosedTopic_isADraft() {
        projector.on(created());
        projector.on(new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW));
        projector.on(new TopicEvent.TopicClosedEvent(TOPIC, new ModerationNote("DMCA"), WRITER, NOW));

        assertEquals(TopicStatus.DRAFT, quota.topicStatuses.get(TOPIC));
    }

    @Test
    void questionFacts_followItsStatus() {
        projector.on(questionCreated(QUESTION, TOPIC, WRITER));
        assertEquals(QuestionStatus.PENDING, quota.questionStatuses.get(QUESTION));

        projector.on(new QuestionEvent.QuestionRejectedEvent(QUESTION, TOPIC, new ModerationNote("non"), CREATOR, NOW));
        assertEquals(QuestionStatus.REJECTED, quota.questionStatuses.get(QUESTION));

        projector.on(new QuestionEvent.QuestionResubmittedEvent(QUESTION, TOPIC, WRITER, NOW));
        projector.on(new QuestionEvent.QuestionApprovedEvent(QUESTION, TOPIC, CREATOR, NOW));
        assertEquals(QuestionStatus.APPROVED, quota.questionStatuses.get(QUESTION));

        projector.on(new QuestionEvent.QuestionDeletedEvent(QUESTION, TOPIC, CREATOR, NOW));
        assertTrue(quota.questionStatuses.isEmpty());
    }

    @Test
    void aDeletedAccount_isForgotten() {
        projector.on(new UserEvent.UserAccountDeletedEvent(CREATOR_USER, new AccountDeletionIdentifier("d-1"), NOW));

        assertEquals(CREATOR, quota.forgotten);
    }

    private static TopicEvent.TopicCreatedEvent created() {
        return new TopicEvent.TopicCreatedEvent(TOPIC, CREATOR, null, null, null, null, null, null, false, NOW);
    }

    private static QuestionEvent.QuestionCreatedEvent questionCreated(QuestionIdentifier questionId,
                                                                      TopicIdentifier topicId,
                                                                      PlayerIdentifier authorId) {
        return new QuestionEvent.QuestionCreatedEvent(questionId, topicId, null, null, null, authorId, NOW);
    }

    /** Les tables {@code cmd_*} en mémoire, chaque ligne par son identifiant. */
    private static final class InMemoryQuota implements CreationQuotaRepositoryPort {

        private final Map<TopicIdentifier, TopicStatus> topicStatuses = new HashMap<>();
        private final Map<QuestionIdentifier, QuestionStatus> questionStatuses = new HashMap<>();
        private PlayerIdentifier forgotten;

        @Override
        public void saveTopic(TopicIdentifier topicId, PlayerIdentifier creatorId, TopicStatus status) {
            topicStatuses.put(topicId, status);
        }

        @Override
        public void updateTopicStatus(TopicIdentifier topicId, TopicStatus status) {
            topicStatuses.computeIfPresent(topicId, (id, current) -> status);
        }

        @Override
        public void deleteTopic(TopicIdentifier topicId) {
            topicStatuses.remove(topicId);
        }

        @Override
        public void saveQuestion(QuestionIdentifier questionId, TopicIdentifier topicId, PlayerIdentifier authorId,
                                 QuestionStatus status) {
            questionStatuses.put(questionId, status);
        }

        @Override
        public void updateQuestionStatus(QuestionIdentifier questionId, QuestionStatus status) {
            questionStatuses.computeIfPresent(questionId, (id, current) -> status);
        }

        @Override
        public void deleteQuestion(QuestionIdentifier questionId) {
            questionStatuses.remove(questionId);
        }

        @Override
        public void forget(PlayerIdentifier playerId) {
            forgotten = playerId;
        }
    }
}
