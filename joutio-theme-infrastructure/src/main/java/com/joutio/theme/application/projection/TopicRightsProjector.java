package com.joutio.theme.application.projection;

import com.joutio.identity.domain.event.UserEvent.UserAccountDeletedEvent;
import com.joutio.identity.domain.event.UserEvent.UserPremiumExpiredEvent;
import com.joutio.identity.domain.event.UserEvent.UserPremiumGrantedEvent;
import com.joutio.identity.domain.event.UserEvent.UserPremiumRevokedEvent;
import com.joutio.identity.domain.event.UserEvent.UserStaffGrantedEvent;
import com.joutio.identity.domain.event.UserEvent.UserStaffRevokedEvent;
import com.joutio.theme.application.port.out.TopicRightsRepositoryPort;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.model.PlayerPlan;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * La mini-projection côté commande des droits ({@code cmd_player_rights}, {@code cmd_topic_member}), lue par
 * {@code RequesterRightsPort}, {@code TopicTeamPort} et {@code CreationQuotaPort}, jamais par un {@code @QueryHandler}.
 * Groupe dédié, rejouable, avec son propre token ; seule source de ses tables : identity écrit le plan et le rôle
 * d'administrateur, les équipes viennent des sujets de theme. Une ligne par fait, enregistrée par son identifiant : un rejeu redonne le même état.
 */
@Component
@ProcessingGroup("theme-command-rights")
public class TopicRightsProjector {

    private final TopicRightsRepositoryPort rights;

    public TopicRightsProjector(TopicRightsRepositoryPort rights) {
        this.rights = rights;
    }

    // ── Plan Premium (identity) ──

    @EventHandler
    @Transactional
    public void on(UserPremiumGrantedEvent event) {
        rights.savePlan(new PlayerIdentifier(event.userId().value()), PlayerPlan.PREMIUM);
    }

    @EventHandler
    @Transactional
    public void on(UserPremiumRevokedEvent event) {
        rights.savePlan(new PlayerIdentifier(event.userId().value()), PlayerPlan.FREE);
    }

    @EventHandler
    @Transactional
    public void on(UserPremiumExpiredEvent event) {
        rights.savePlan(new PlayerIdentifier(event.userId().value()), PlayerPlan.FREE);
    }

    // ── Rôle d'administrateur (identity) ──

    @EventHandler
    @Transactional
    public void on(UserStaffGrantedEvent event) {
        rights.saveStaff(new PlayerIdentifier(event.userId().value()), true);
    }

    @EventHandler
    @Transactional
    public void on(UserStaffRevokedEvent event) {
        rights.saveStaff(new PlayerIdentifier(event.userId().value()), false);
    }

    @EventHandler
    @Transactional
    public void on(UserAccountDeletedEvent event) {
        rights.forget(new PlayerIdentifier(event.userId().value()));
    }

    // ── Équipes des sujets ──

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicCreatedEvent event) {
        rights.saveMember(event.topicId(), event.creatorId(), TopicTeamRole.CREATOR);
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicMemberAddedEvent event) {
        rights.saveMember(event.topicId(), event.memberId(), event.role());
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicMemberRoleUpdatedEvent event) {
        rights.saveMember(event.topicId(), event.memberId(), event.role());
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicMemberRemovedEvent event) {
        rights.deleteMember(event.topicId(), event.memberId());
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicDeletedEvent event) {
        rights.deleteTeam(event.topicId());
    }
}
