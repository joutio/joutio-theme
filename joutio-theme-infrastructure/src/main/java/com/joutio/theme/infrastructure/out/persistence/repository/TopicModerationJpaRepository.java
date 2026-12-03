package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.TopicModerationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicModerationJpaRepository extends JpaRepository<TopicModerationEntity, String> {
}
