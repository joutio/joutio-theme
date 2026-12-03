package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.model.TopicPopularity;
import com.joutio.theme.domain.port.out.TopicPopularityRepositoryPort;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicPopularityEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicPopularityJpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class TopicPopularityRepositoryAdapter implements TopicPopularityRepositoryPort {

    private final TopicPopularityJpaRepository repository;

    public TopicPopularityRepositoryAdapter(TopicPopularityJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void save(TopicPopularity popularity) {
        TopicPopularityEntity entity = new TopicPopularityEntity();
        entity.setTopicId(popularity.topicId());
        entity.setFollowers(popularity.followers());
        entity.setGames(popularity.games());
        entity.setApprovedQuestions(popularity.approvedQuestions());
        entity.setFreshAt(popularity.freshAt());
        entity.setVersion(popularity.version());
        repository.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TopicPopularity> findById(String topicId) {
        return repository.findById(topicId).map(TopicPopularityRepositoryAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, TopicPopularity> findAllById(Collection<String> topicIds) {
        return repository.findAllById(topicIds).stream()
                .map(TopicPopularityRepositoryAdapter::toDomain)
                .collect(Collectors.toMap(TopicPopularity::topicId, popularity -> popularity));
    }

    private static TopicPopularity toDomain(TopicPopularityEntity entity) {
        return new TopicPopularity(entity.getTopicId(), entity.getFollowers(), entity.getGames(),
                entity.getApprovedQuestions(), entity.getFreshAt(), entity.getVersion());
    }
}
