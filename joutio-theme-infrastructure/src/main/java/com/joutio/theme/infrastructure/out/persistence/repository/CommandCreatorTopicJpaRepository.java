package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.CommandCreatorTopicJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommandCreatorTopicJpaRepository extends JpaRepository<CommandCreatorTopicJpaEntity, String> {

    long countByCreatorIdAndStatus(String creatorId, String status);

    List<CommandCreatorTopicJpaEntity> findByCreatorId(String creatorId);
}
