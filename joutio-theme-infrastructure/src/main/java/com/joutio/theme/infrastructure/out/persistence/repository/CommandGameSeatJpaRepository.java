package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.CommandGameSeatJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandGameSeatKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommandGameSeatJpaRepository extends JpaRepository<CommandGameSeatJpaEntity, CommandGameSeatKey> {

    List<CommandGameSeatJpaEntity> findByIdGameId(String gameId);

    void deleteByIdGameId(String gameId);

    void deleteByIdPlayerId(String playerId);
}
