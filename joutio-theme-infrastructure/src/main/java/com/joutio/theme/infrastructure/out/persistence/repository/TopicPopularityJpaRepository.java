package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.TopicPopularityEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicPopularityJpaRepository extends JpaRepository<TopicPopularityEntity, String> {
}
