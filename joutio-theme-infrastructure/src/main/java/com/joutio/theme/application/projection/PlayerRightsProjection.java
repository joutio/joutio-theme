package com.joutio.theme.application.projection;

import com.joutio.identity.domain.event.UserEvent.UserAccountDeletedEvent;
import com.joutio.identity.domain.event.UserEvent.UserPremiumExpiredEvent;
import com.joutio.identity.domain.event.UserEvent.UserPremiumGrantedEvent;
import com.joutio.identity.domain.event.UserEvent.UserPremiumRevokedEvent;
import com.joutio.identity.domain.event.UserEvent.UserStaffGrantedEvent;
import com.joutio.identity.domain.event.UserEvent.UserStaffRevokedEvent;
import com.joutio.theme.application.port.out.PlayerRightsRepositoryPort;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.model.PlayerPlan;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Les droits des joueurs pour les requêtes ({@code player_rights}), tirés du Premium et du rôle staff d'identity. */
@Component
@ProcessingGroup("theme-projection")
public class PlayerRightsProjection {

    private final PlayerRightsRepositoryPort rights;

    public PlayerRightsProjection(PlayerRightsRepositoryPort rights) {
        this.rights = rights;
    }

    @EventHandler
    @Transactional
    public void on(UserPremiumGrantedEvent event) {
        rights.savePlan(playerOf(event.userId()), PlayerPlan.PREMIUM);
    }

    @EventHandler
    @Transactional
    public void on(UserPremiumRevokedEvent event) {
        rights.savePlan(playerOf(event.userId()), PlayerPlan.FREE);
    }

    @EventHandler
    @Transactional
    public void on(UserPremiumExpiredEvent event) {
        rights.savePlan(playerOf(event.userId()), PlayerPlan.FREE);
    }

    @EventHandler
    @Transactional
    public void on(UserStaffGrantedEvent event) {
        rights.saveStaff(playerOf(event.userId()), true);
    }

    @EventHandler
    @Transactional
    public void on(UserStaffRevokedEvent event) {
        rights.saveStaff(playerOf(event.userId()), false);
    }

    @EventHandler
    @Transactional
    public void on(UserAccountDeletedEvent event) {
        rights.delete(playerOf(event.userId()));
    }

    private static PlayerIdentifier playerOf(com.joutio.identity.domain.identifier.UserIdentifier userId) {
        return new PlayerIdentifier(userId.value());
    }
}
