package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.QuestionAnswerRecordKey;
import com.joutio.theme.infrastructure.out.persistence.entity.QuestionAnswerRecordJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionAnswerRecordJpaRepository extends JpaRepository<QuestionAnswerRecordJpaEntity, QuestionAnswerRecordKey> {
}
