package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.model.TopicFollow;
import com.joutio.theme.domain.port.out.TopicFollowRepositoryPort;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicFollowerRefEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicFollowerRefId;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicFollowerRefJpaRepository;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
public class TopicFollowerRefRepositoryAdapter implements TopicFollowRepositoryPort {

    private final TopicFollowerRefJpaRepository repository;

    public TopicFollowerRefRepositoryAdapter(TopicFollowerRefJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void save(TopicFollow follow) {
        TopicFollowerRefEntity entity = new TopicFollowerRefEntity();
        entity.setId(new TopicFollowerRefId(follow.topicId(), follow.userId()));
        entity.setFollowed(follow.followed());
        entity.setFollowedAt(follow.changedAt());
        entity.setVersion(follow.version());
        repository.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TopicFollow> findById(String topicId, String userId) {
        return repository.findById(new TopicFollowerRefId(topicId, userId)).map(TopicFollowerRefRepositoryAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TopicFollow> findFollowedBy(String userId, int limit) {
        return repository.findFollowedBy(userId, Limit.of(limit)).stream()
                .map(TopicFollowerRefRepositoryAdapter::toDomain)
                .toList();
    }

    private static TopicFollow toDomain(TopicFollowerRefEntity entity) {
        return new TopicFollow(entity.getId().getUserId() + ":" + entity.getId().getTopicId(),
                entity.getId().getTopicId(), entity.getId().getUserId(), entity.isFollowed(), entity.getFollowedAt(),
                entity.getVersion());
    }
}
