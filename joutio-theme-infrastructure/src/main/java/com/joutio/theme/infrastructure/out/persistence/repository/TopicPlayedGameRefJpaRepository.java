package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.TopicPlayedGameRefEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicPlayedGameRefJpaRepository extends JpaRepository<TopicPlayedGameRefEntity, String> {
}
