package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.constant.JoutioConstants;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Les plafonds de création du plan du créateur, et le gel d'un créateur gratuit au-delà du plafond. */
class TopicQuotaTest {

    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");
    private static final PlayerIdentifier CREATOR = new PlayerIdentifier("creator");
    private static final PlayerIdentifier SYSTEM = new PlayerIdentifier(JoutioConstants.SYSTEM_USER_ID);

    @Test
    void publish_withRoomLeft_isAllowed() {
        assertDoesNotThrow(() -> quota(PlayerPlan.FREE, 0, TopicStatus.DRAFT, 30).requireRoomToPublish());
    }

    @Test
    void publish_whenTheFreePlanIsFull_isRejectedWithItsLimit() {
        TopicProblems.TopicQuotaExceededProblem problem = assertThrows(TopicProblems.TopicQuotaExceededProblem.class,
                () -> quota(PlayerPlan.FREE, 1, TopicStatus.DRAFT, 0).requireRoomToPublish());

        assertEquals(1, problem.getContext().get("limit"));
        assertEquals(10, problem.getContext().get("premiumLimit"));
    }

    @Test
    void publish_premium_hasTenTopics() {
        assertDoesNotThrow(() -> quota(PlayerPlan.PREMIUM, 9, TopicStatus.DRAFT, 0).requireRoomToPublish());
        assertThrows(TopicProblems.TopicQuotaExceededProblem.class,
                () -> quota(PlayerPlan.PREMIUM, 10, TopicStatus.DRAFT, 0).requireRoomToPublish());
    }

    @Test
    void publish_overTheQuestionLimit_isRejected() {
        assertThrows(QuestionProblems.QuestionQuotaExceededProblem.class,
                () -> quota(PlayerPlan.FREE, 0, TopicStatus.DRAFT, 31).requireRoomToPublish());
    }

    @Test
    void aQuestionMore_atTheLimit_isRejected_butPremiumHasMoreRoom() {
        assertThrows(QuestionProblems.QuestionQuotaExceededProblem.class,
                () -> quota(PlayerPlan.FREE, 0, TopicStatus.DRAFT, 30).requireRoomForAQuestion());
        assertDoesNotThrow(() -> quota(PlayerPlan.PREMIUM, 0, TopicStatus.DRAFT, 30).requireRoomForAQuestion());
    }

    @Test
    void aPublishedTopicOfAFreeCreatorOverTheLimit_isFrozen() {
        assertThrows(TopicProblems.TopicOverQuotaProblem.class,
                () -> quota(PlayerPlan.FREE, 2, TopicStatus.PUBLISHED, 0).requireNotFrozen());
        assertThrows(TopicProblems.TopicOverQuotaProblem.class,
                () -> quota(PlayerPlan.FREE, 2, TopicStatus.PUBLISHED, 0).requireRoomForAQuestion());
    }

    @Test
    void aDraft_orAPremiumCreator_isNeverFrozen() {
        assertDoesNotThrow(() -> quota(PlayerPlan.FREE, 2, TopicStatus.DRAFT, 0).requireNotFrozen());
        assertDoesNotThrow(() -> quota(PlayerPlan.PREMIUM, 2, TopicStatus.PUBLISHED, 0).requireNotFrozen());
    }

    @Test
    void theSystemAccount_isNotCapped() {
        TopicQuota system = new TopicQuota(TOPIC, new CreatorQuota(SYSTEM, PlayerPlan.FREE, 50), TopicStatus.PUBLISHED,
                500);

        assertDoesNotThrow(system::requireRoomToPublish);
        assertDoesNotThrow(system::requireRoomForAQuestion);
        assertDoesNotThrow(system::requireNotFrozen);
    }

    private static TopicQuota quota(PlayerPlan plan, long publishedTopics, TopicStatus status, long questions) {
        return new TopicQuota(TOPIC, new CreatorQuota(CREATOR, plan, publishedTopics), status, questions);
    }
}
