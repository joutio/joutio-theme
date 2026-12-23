package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.CommandGameQuestionJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandGameQuestionKey;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommandGameQuestionJpaRepository extends JpaRepository<CommandGameQuestionJpaEntity, CommandGameQuestionKey> {

    void deleteByIdGameId(String gameId);
}
