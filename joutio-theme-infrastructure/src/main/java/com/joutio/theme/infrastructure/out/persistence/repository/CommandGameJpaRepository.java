package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.CommandGameJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommandGameJpaRepository extends JpaRepository<CommandGameJpaEntity, String> {
}
