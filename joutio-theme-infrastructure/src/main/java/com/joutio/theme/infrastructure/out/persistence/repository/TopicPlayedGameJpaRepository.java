package com.joutio.theme.infrastructure.out.persistence.repository;

import java.time.Instant;
import java.util.List;

import com.joutio.theme.infrastructure.out.persistence.entity.TopicPlayedGameJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicPlayedGameJpaRepository extends JpaRepository<TopicPlayedGameJpaEntity, String> {

    List<TopicPlayedGameJpaEntity> findByPlayedAtGreaterThanEqual(Instant since);

    int countByTopicId(String topicId);
}
