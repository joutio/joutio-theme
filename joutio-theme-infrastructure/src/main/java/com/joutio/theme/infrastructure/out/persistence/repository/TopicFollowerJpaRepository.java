package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.TopicFollowerKey;
import java.util.List;

import com.joutio.theme.infrastructure.out.persistence.entity.TopicFollowerJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicFollowerJpaRepository extends JpaRepository<TopicFollowerJpaEntity, TopicFollowerKey> {

    List<TopicFollowerJpaEntity> findByIdPlayerId(String playerId);

    int countByIdTopicId(String topicId);
}
