package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.port.out.TopicModerationRepositoryPort;
import com.joutio.theme.domain.query.TopicModeration;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicModerationJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicModerationJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
@SecondaryAdapter
public class TopicModerationRepositoryAdapter implements TopicModerationRepositoryPort {

    private final TopicModerationJpaRepository moderations;

    public TopicModerationRepositoryAdapter(TopicModerationJpaRepository moderations) {
        this.moderations = moderations;
    }

    @Override
    @Transactional
    public TopicModeration save(TopicModeration moderation) {
        TopicModerationJpaEntity entity = moderations.findById(moderation.topicId().value())
                .orElseGet(TopicModerationJpaEntity::new);
        entity.setTopicId(moderation.topicId().value());
        entity.setPendingQuestions(moderation.pendingQuestions());
        entity.setReportedQuestions(moderation.reportedQuestions());
        entity.setSuspendedQuestions(moderation.suspendedQuestions());
        return toModeration(moderations.saveAndFlush(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TopicModeration> find(TopicIdentifier topicId) {
        return moderations.findById(topicId.value()).map(TopicModerationRepositoryAdapter::toModeration);
    }

    @Override
    @Transactional
    public void delete(TopicIdentifier topicId) {
        moderations.deleteById(topicId.value());
    }

    @Override
    @Transactional
    public void deleteAll() {
        moderations.deleteAllInBatch();
    }

    private static TopicModeration toModeration(TopicModerationJpaEntity entity) {
        return new TopicModeration(
                new TopicIdentifier(entity.getTopicId()),
                entity.getPendingQuestions(),
                entity.getReportedQuestions(),
                entity.getSuspendedQuestions(),
                entity.getVersion());
    }
}
