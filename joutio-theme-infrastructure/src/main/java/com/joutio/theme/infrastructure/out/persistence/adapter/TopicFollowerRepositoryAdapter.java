package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.port.out.TopicFollowerRepositoryPort;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicFollowerJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicFollowerKey;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicFollowerJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Component
@SecondaryAdapter
public class TopicFollowerRepositoryAdapter implements TopicFollowerRepositoryPort {

    private final TopicFollowerJpaRepository followers;

    public TopicFollowerRepositoryAdapter(TopicFollowerJpaRepository followers) {
        this.followers = followers;
    }

    @Override
    @Transactional
    public void add(TopicIdentifier topicId, PlayerIdentifier playerId) {
        TopicFollowerJpaEntity entity = new TopicFollowerJpaEntity();
        entity.setId(new TopicFollowerKey(topicId.value(), playerId.value()));
        followers.save(entity);
    }

    @Override
    @Transactional
    public void remove(TopicIdentifier topicId, PlayerIdentifier playerId) {
        followers.deleteById(new TopicFollowerKey(topicId.value(), playerId.value()));
    }

    @Override
    @Transactional
    public List<TopicIdentifier> removeAllOf(PlayerIdentifier playerId) {
        List<TopicFollowerJpaEntity> follows = followers.findByIdPlayerId(playerId.value());
        List<TopicIdentifier> topicIds = new ArrayList<>();
        for (TopicFollowerJpaEntity follow : follows) {
            topicIds.add(new TopicIdentifier(follow.getId().topicId()));
        }
        followers.deleteAll(follows);
        return topicIds;
    }

    @Override
    @Transactional(readOnly = true)
    public int countByTopic(TopicIdentifier topicId) {
        return followers.countByIdTopicId(topicId.value());
    }

    @Override
    @Transactional
    public void deleteAll() {
        followers.deleteAllInBatch();
    }
}
