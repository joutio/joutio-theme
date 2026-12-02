package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.TopicFollowerRefEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicFollowerRefId;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TopicFollowerRefJpaRepository extends JpaRepository<TopicFollowerRefEntity, TopicFollowerRefId> {

    @Query("SELECT COUNT(e) FROM TopicFollowerRefEntity e WHERE e.id.topicId = :topicId")
    int countByTopicId(@Param("topicId") String topicId);

    @Query("SELECT e.id.topicId FROM TopicFollowerRefEntity e WHERE e.id.userId = :userId ORDER BY e.followedAt DESC")
    List<String> topicIdsFollowedBy(@Param("userId") String userId, Limit limit);
}
