package com.joutio.theme.infrastructure.out.persistence.repository;

import java.time.Instant;
import java.util.List;

import com.joutio.theme.infrastructure.out.persistence.entity.QuestionReportJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionReportJpaRepository extends JpaRepository<QuestionReportJpaEntity, String> {

    List<QuestionReportJpaEntity> findByQuestionId(String questionId);

    List<QuestionReportJpaEntity> findByQuestionIdAndStatus(String questionId, String status);

    List<QuestionReportJpaEntity> findByReporterId(String reporterId);

    List<QuestionReportJpaEntity> findByQuestionIdAndCreatedAtGreaterThanEqual(String questionId, Instant since);

    long countByStatus(String status);
}
