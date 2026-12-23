package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.WorkshopTopicJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.WorkshopTopicKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface WorkshopTopicJpaRepository extends JpaRepository<WorkshopTopicJpaEntity, WorkshopTopicKey>,
        JpaSpecificationExecutor<WorkshopTopicJpaEntity> {
}
