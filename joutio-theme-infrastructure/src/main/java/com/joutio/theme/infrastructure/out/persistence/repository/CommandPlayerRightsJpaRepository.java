package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.CommandPlayerRightsJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommandPlayerRightsJpaRepository extends JpaRepository<CommandPlayerRightsJpaEntity, String> {
}
