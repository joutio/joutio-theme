package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import org.jmolecules.ddd.types.ValueObject;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ce qu'un sujet occupe dans le plan de son créateur ({@link CreatorQuota}) : son statut et ses questions qui occupent
 * une place. Il juge les plafonds de {@link PlayerPlan} et le gel.
 *
 * @param countedQuestions ses questions dans {@link #COUNTED_QUESTIONS}
 */
public record TopicQuota(TopicIdentifier topicId,
                         CreatorQuota creator,
                         TopicStatus status,
                         long countedQuestions) implements ValueObject {

    /** Les questions qui occupent une place dans le plafond du sujet : ni les archivées ni les rejetées. */
    public static final Set<QuestionStatus> COUNTED_QUESTIONS =
            EnumSet.of(QuestionStatus.PENDING, QuestionStatus.APPROVED, QuestionStatus.SUSPENDED);

    /** Publication : place libre parmi les autres sujets publiés du créateur, et sujet dans le plafond de questions. */
    public void requireRoomToPublish() {
        if (creator.exempt()) {
            return;
        }
        int maxTopics = creator.plan().maxPublishedTopics();
        if (otherPublishedTopics() >= maxTopics) {
            throw new TopicProblems.TopicQuotaExceededProblem(
                    topicId.value(), maxTopics, PlayerPlan.PREMIUM.maxPublishedTopics());
        }
        int maxQuestions = creator.plan().maxQuestionsPerTopic();
        if (countedQuestions > maxQuestions) {
            throw new QuestionProblems.QuestionQuotaExceededProblem(
                    topicId.value(), maxQuestions, PlayerPlan.PREMIUM.maxQuestionsPerTopic());
        }
    }

    /** Une question de plus : sujet non gelé et place libre dans le plafond de questions. */
    public void requireRoomForAQuestion() {
        requireNotFrozen();
        if (creator.exempt()) {
            return;
        }
        int maxQuestions = creator.plan().maxQuestionsPerTopic();
        if (countedQuestions >= maxQuestions) {
            throw new QuestionProblems.QuestionQuotaExceededProblem(
                    topicId.value(), maxQuestions, PlayerPlan.PREMIUM.maxQuestionsPerTopic());
        }
    }

    /** Modification du sujet ou d'une de ses questions : refusée si le sujet publié est gelé. */
    public void requireNotFrozen() {
        if (frozen()) {
            throw new TopicProblems.TopicOverQuotaProblem(
                    topicId.value(),
                    PlayerPlan.FREE.maxPublishedTopics(),
                    PlayerPlan.PREMIUM.maxPublishedTopics(),
                    creator.publishedTopics());
        }
    }

    /** Gel : un sujet publié d'un créateur gelé ({@link CreatorQuota#frozen}) ; un brouillon ne l'est jamais. */
    public boolean frozen() {
        return status == TopicStatus.PUBLISHED && creator.frozen();
    }

    /** Le plafond de questions du sujet, celui du plan de son créateur. */
    public int maxQuestions() {
        return creator.plan().maxQuestionsPerTopic();
    }

    private long otherPublishedTopics() {
        if (status == TopicStatus.PUBLISHED) {
            return creator.publishedTopics() - 1;
        }
        return creator.publishedTopics();
    }
}
