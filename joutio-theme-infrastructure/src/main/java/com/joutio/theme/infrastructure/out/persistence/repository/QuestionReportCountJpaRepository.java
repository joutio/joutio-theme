package com.joutio.theme.infrastructure.out.persistence.repository;

import org.springframework.data.domain.Limit;

import java.util.Collection;
import java.util.List;

import com.joutio.theme.infrastructure.out.persistence.entity.QuestionReportCountJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionReportCountJpaRepository extends JpaRepository<QuestionReportCountJpaEntity, String> {

    List<QuestionReportCountJpaEntity> findByQuestionIdIn(Collection<String> questionIds);

    List<QuestionReportCountJpaEntity> findByTopicIdAndOpenReportsGreaterThanOrderByLastReportedAtDesc(
            String topicId,
            int openReports,
            Limit limit);

    int countByTopicIdAndOpenReportsGreaterThan(String topicId, int openReports);

    long countByOpenReportsGreaterThan(int openReports);
}
