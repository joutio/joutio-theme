package com.joutio.theme.infrastructure.out.persistence.repository;

import java.util.List;

import com.joutio.theme.infrastructure.out.persistence.entity.TopicCardJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface TopicCardJpaRepository extends JpaRepository<TopicCardJpaEntity, String>, JpaSpecificationExecutor<TopicCardJpaEntity> {

    List<TopicCardJpaEntity> findByStatus(String status);

    List<TopicCardJpaEntity> findByStatusAndCategoryOrderByFollowersDescNameFrAsc(String status, String category);
}
