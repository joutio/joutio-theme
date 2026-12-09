package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.QuestionEditorJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface QuestionEditorJpaRepository extends JpaRepository<QuestionEditorJpaEntity, String>, JpaSpecificationExecutor<QuestionEditorJpaEntity> {
}
