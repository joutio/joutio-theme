package com.joutio.theme.infrastructure.out.persistence.repository;

import java.util.Collection;
import java.util.List;

import com.joutio.theme.infrastructure.out.persistence.entity.TopicPopularityJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicPopularityJpaRepository extends JpaRepository<TopicPopularityJpaEntity, String> {

    List<TopicPopularityJpaEntity> findByTopicIdIn(Collection<String> topicIds);
}
