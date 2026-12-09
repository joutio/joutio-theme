package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.TopicSeedLockJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicSeedLockJpaRepository extends JpaRepository<TopicSeedLockJpaEntity, String> {
}
