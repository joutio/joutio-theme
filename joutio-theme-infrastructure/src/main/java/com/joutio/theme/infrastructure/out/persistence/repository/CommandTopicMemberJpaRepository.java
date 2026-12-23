package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.CommandTopicMemberJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandTopicMemberKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface CommandTopicMemberJpaRepository extends JpaRepository<CommandTopicMemberJpaEntity, CommandTopicMemberKey> {

    List<CommandTopicMemberJpaEntity> findByIdPlayerIdAndRole(String playerId, String role);

    void deleteByIdTopicIdIn(Collection<String> topicIds);

    void deleteByIdPlayerId(String playerId);
}
