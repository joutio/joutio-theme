package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.PlayerRightsJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerRightsJpaRepository extends JpaRepository<PlayerRightsJpaEntity, String> {
}
