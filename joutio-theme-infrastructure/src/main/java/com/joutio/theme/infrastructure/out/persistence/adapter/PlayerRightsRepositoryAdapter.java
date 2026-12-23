package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.application.port.out.PlayerRightsRepositoryPort;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.model.PlayerPlan;
import com.joutio.theme.domain.model.RequesterRights;
import com.joutio.theme.infrastructure.out.persistence.entity.PlayerRightsJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.PlayerRightsJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@SecondaryAdapter
public class PlayerRightsRepositoryAdapter implements PlayerRightsRepositoryPort {

    private final PlayerRightsJpaRepository rights;

    public PlayerRightsRepositoryAdapter(PlayerRightsJpaRepository rights) {
        this.rights = rights;
    }

    @Override
    @Transactional
    public void savePlan(PlayerIdentifier playerId, PlayerPlan plan) {
        PlayerRightsJpaEntity entity = entityOf(playerId);
        entity.setPlan(plan.name());
        rights.save(entity);
    }

    @Override
    @Transactional
    public void saveStaff(PlayerIdentifier playerId, boolean staff) {
        PlayerRightsJpaEntity entity = entityOf(playerId);
        entity.setStaff(staff);
        rights.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public RequesterRights rightsOf(PlayerIdentifier playerId) {
        return rights.findById(playerId.value())
                .map(entity -> RequesterRights.of(playerId, PlayerPlan.valueOf(entity.getPlan()), entity.isStaff()))
                .orElseGet(() -> RequesterRights.of(playerId, PlayerPlan.FREE, false));
    }

    @Override
    @Transactional
    public void delete(PlayerIdentifier playerId) {
        rights.deleteById(playerId.value());
    }

    private PlayerRightsJpaEntity entityOf(PlayerIdentifier playerId) {
        return rights.findById(playerId.value()).orElseGet(() -> {
            PlayerRightsJpaEntity created = new PlayerRightsJpaEntity();
            created.setPlayerId(playerId.value());
            created.setPlan(PlayerPlan.FREE.name());
            return created;
        });
    }
}
