package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.application.port.out.CreationQuotaPort;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.PlayerPlan;
import com.joutio.theme.domain.model.CreatorQuota;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.TopicQuota;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandPlayerRightsJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandCreatorTopicJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandTopicQuestionJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Les faits des plafonds de création, lus dans les tables {@code cmd_*} : le plan du créateur ({@link PlayerPlan#FREE}
 * sans ligne), ses sujets publiés et les questions comptées d'un sujet, par des comptages indexés. Aucune règle.
 */
@Component
@SecondaryAdapter
public class CreationQuotaAdapter implements CreationQuotaPort {

    private static final List<String> COUNTED_QUESTIONS = TopicQuota.COUNTED_QUESTIONS.stream()
            .map(QuestionStatus::name)
            .toList();

    private final CommandPlayerRightsJpaRepository plans;
    private final CommandCreatorTopicJpaRepository topics;
    private final CommandTopicQuestionJpaRepository questions;

    public CreationQuotaAdapter(CommandPlayerRightsJpaRepository plans,
                                CommandCreatorTopicJpaRepository topics,
                                CommandTopicQuestionJpaRepository questions) {
        this.plans = plans;
        this.topics = topics;
        this.questions = questions;
    }

    @Override
    @Transactional(readOnly = true)
    public TopicQuota quotaOf(TopicIdentifier topicId, PlayerIdentifier creatorId, TopicStatus status) {
        PlayerPlan plan = plans.findById(creatorId.value())
                .map(entity -> PlayerPlan.valueOf(entity.getPlan()))
                .orElse(PlayerPlan.FREE);
        long publishedTopics = topics.countByCreatorIdAndStatus(creatorId.value(), TopicStatus.PUBLISHED.name());
        long countedQuestions = questions.countByTopicIdAndStatusIn(topicId.value(), COUNTED_QUESTIONS);
        return new TopicQuota(topicId, new CreatorQuota(creatorId, plan, publishedTopics), status, countedQuestions);
    }

    @Override
    @Transactional(readOnly = true)
    public @Nullable TopicQuota quotaOf(TopicIdentifier topicId) {
        return topics.findById(topicId.value())
                .map(topic -> quotaOf(
                        topicId,
                        new PlayerIdentifier(topic.getCreatorId()),
                        TopicStatus.valueOf(topic.getStatus())))
                .orElse(null);
    }
}
