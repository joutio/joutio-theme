package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.QuestionAnswerStatsJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionAnswerStatsJpaRepository extends JpaRepository<QuestionAnswerStatsJpaEntity, String> {
}
