package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.TopicModerationJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicModerationJpaRepository extends JpaRepository<TopicModerationJpaEntity, String> {
}
