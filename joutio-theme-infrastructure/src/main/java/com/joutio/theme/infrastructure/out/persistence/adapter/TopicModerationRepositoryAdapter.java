package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.model.TopicModeration;
import com.joutio.theme.domain.port.out.TopicModerationRepositoryPort;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicModerationEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicModerationJpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
public class TopicModerationRepositoryAdapter implements TopicModerationRepositoryPort {

    private final TopicModerationJpaRepository repository;

    public TopicModerationRepositoryAdapter(TopicModerationJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void save(TopicModeration moderation) {
        TopicModerationEntity entity = new TopicModerationEntity();
        entity.setTopicId(moderation.topicId());
        entity.setPendingQuestions(moderation.pendingQuestions());
        entity.setReportedQuestions(moderation.reportedQuestions());
        entity.setSuspendedQuestions(moderation.suspendedQuestions());
        entity.setVersion(moderation.version());
        repository.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TopicModeration> findById(String topicId) {
        return repository.findById(topicId).map(entity -> new TopicModeration(entity.getTopicId(),
                entity.getPendingQuestions(), entity.getReportedQuestions(), entity.getSuspendedQuestions(),
                entity.getVersion()));
    }
}
