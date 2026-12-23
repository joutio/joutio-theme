package com.joutio.theme.infrastructure.out.persistence.repository;

import java.util.Collection;
import java.util.List;

import com.joutio.theme.infrastructure.out.persistence.entity.QuestionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionJpaRepository extends JpaRepository<QuestionJpaEntity, String> {

    List<QuestionJpaEntity> findByTopicId(String topicId);

    List<QuestionJpaEntity> findByTopicIdAndStatus(String topicId, String status);

    List<QuestionJpaEntity> findByCreatorId(String creatorId);

    List<QuestionJpaEntity> findByImageUrlIn(Collection<String> imageUrls);

    int countByTopicIdAndStatus(String topicId, String status);

    long countByTopicIdAndStatusIn(String topicId, Collection<String> statuses);

    long countByStatus(String status);
}
