package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.port.out.TopicPopularityRepositoryPort;
import com.joutio.theme.domain.query.TopicPopularity;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicPopularityJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicPopularityJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@SecondaryAdapter
public class TopicPopularityRepositoryAdapter implements TopicPopularityRepositoryPort {

    private final TopicPopularityJpaRepository popularities;

    public TopicPopularityRepositoryAdapter(TopicPopularityJpaRepository popularities) {
        this.popularities = popularities;
    }

    @Override
    @Transactional
    public TopicPopularity save(TopicPopularity popularity) {
        TopicPopularityJpaEntity entity = popularities.findById(popularity.topicId().value())
                .orElseGet(TopicPopularityJpaEntity::new);
        entity.setTopicId(popularity.topicId().value());
        entity.setFollowers(popularity.followers());
        entity.setGames(popularity.games());
        entity.setApprovedQuestions(popularity.approvedQuestions());
        entity.setFreshAt(popularity.freshAt());
        return toPopularity(popularities.saveAndFlush(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TopicPopularity> find(TopicIdentifier topicId) {
        return popularities.findById(topicId.value()).map(TopicPopularityRepositoryAdapter::toPopularity);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<TopicIdentifier, TopicPopularity> findAll(Collection<TopicIdentifier> topicIds) {
        List<String> ids = new ArrayList<>();
        for (TopicIdentifier topicId : topicIds) {
            ids.add(topicId.value());
        }
        Map<TopicIdentifier, TopicPopularity> result = new HashMap<>();
        for (TopicPopularityJpaEntity entity : popularities.findByTopicIdIn(ids)) {
            TopicPopularity popularity = toPopularity(entity);
            result.put(popularity.topicId(), popularity);
        }
        return result;
    }

    @Override
    @Transactional
    public void delete(TopicIdentifier topicId) {
        popularities.deleteById(topicId.value());
    }

    @Override
    @Transactional
    public void deleteAll() {
        popularities.deleteAllInBatch();
    }

    private static TopicPopularity toPopularity(TopicPopularityJpaEntity entity) {
        return new TopicPopularity(
                new TopicIdentifier(entity.getTopicId()),
                entity.getFollowers(),
                entity.getGames(),
                entity.getApprovedQuestions(),
                entity.getFreshAt(),
                entity.getVersion());
    }
}
