package com.joutio.theme.application.projection;

import com.joutio.identity.domain.event.UserEvent;
import com.joutio.identity.domain.identifier.AccountDeletionIdentifier;
import com.joutio.identity.domain.identifier.UserIdentifier;
import com.joutio.identity.domain.identifier.UserPremiumIdentifier;
import com.joutio.identity.domain.model.PremiumSource;
import com.joutio.theme.application.port.out.TopicRightsRepositoryPort;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.PlayerPlan;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TopicRightsProjectorTest {

    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");
    private static final PlayerIdentifier CREATOR = new PlayerIdentifier("creator");
    private static final PlayerIdentifier MEMBER = new PlayerIdentifier("member");
    private static final UserIdentifier CREATOR_USER = new UserIdentifier("creator");
    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");

    private final InMemoryRights rights = new InMemoryRights();
    private final TopicRightsProjector projector = new TopicRightsProjector(rights);

    @Test
    void premiumFacts_setThePlayerPlan() {
        projector.on(new UserEvent.UserPremiumGrantedEvent(CREATOR_USER, new UserPremiumIdentifier("p-1"),
                PremiumSource.MANUAL, NOW.plusSeconds(60), CREATOR_USER, NOW));
        assertEquals(PlayerPlan.PREMIUM, rights.plans.get(CREATOR));

        projector.on(new UserEvent.UserPremiumExpiredEvent(CREATOR_USER, new UserPremiumIdentifier("p-1"),
                NOW.plusSeconds(60)));
        assertEquals(PlayerPlan.FREE, rights.plans.get(CREATOR));
    }

    @Test
    void staffFacts_setTheStaffRole() {
        projector.on(new UserEvent.UserStaffGrantedEvent(CREATOR_USER, CREATOR_USER, NOW));
        assertEquals(true, rights.staffs.get(CREATOR));

        projector.on(new UserEvent.UserStaffRevokedEvent(CREATOR_USER, CREATOR_USER, NOW));
        assertEquals(false, rights.staffs.get(CREATOR));
    }

    @Test
    void teamFacts_followTheMembers_andAReplayGivesTheSameState() {
        Runnable history = () -> {
            projector.on(new TopicEvent.TopicCreatedEvent(TOPIC, CREATOR, null, null, null, null, null, null, false,
                    NOW));
            projector.on(new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.WRITER, CREATOR, NOW));
            projector.on(new TopicEvent.TopicMemberRoleUpdatedEvent(TOPIC, MEMBER, TopicTeamRole.ADMIN, CREATOR, NOW));
        };
        history.run();
        Map<String, TopicTeamRole> once = Map.copyOf(rights.members);
        history.run();

        assertEquals(Map.of(key(CREATOR), TopicTeamRole.CREATOR, key(MEMBER), TopicTeamRole.ADMIN), once);
        assertEquals(once, rights.members);

        projector.on(new TopicEvent.TopicMemberRemovedEvent(TOPIC, MEMBER, CREATOR, NOW));
        assertEquals(Map.of(key(CREATOR), TopicTeamRole.CREATOR), rights.members);

        projector.on(new TopicEvent.TopicDeletedEvent(TOPIC, CREATOR, NOW));
        assertTrue(rights.members.isEmpty());
    }

    @Test
    void aDeletedAccount_isForgotten() {
        projector.on(new UserEvent.UserAccountDeletedEvent(CREATOR_USER, new AccountDeletionIdentifier("d-1"), NOW));

        assertEquals(CREATOR, rights.forgotten);
    }

    private static String key(PlayerIdentifier playerId) {
        return TOPIC.value() + "/" + playerId.value();
    }

    /** Les tables {@code cmd_*} en mémoire, chaque ligne par son identifiant. */
    private static final class InMemoryRights implements TopicRightsRepositoryPort {

        private final Map<PlayerIdentifier, PlayerPlan> plans = new HashMap<>();
        private final Map<PlayerIdentifier, Boolean> staffs = new HashMap<>();
        private final Map<String, TopicTeamRole> members = new HashMap<>();
        private PlayerIdentifier forgotten;

        @Override
        public void savePlan(PlayerIdentifier playerId, PlayerPlan plan) {
            plans.put(playerId, plan);
        }

        @Override
        public void saveStaff(PlayerIdentifier playerId, boolean staff) {
            staffs.put(playerId, staff);
        }

        @Override
        public void saveMember(TopicIdentifier topicId, PlayerIdentifier playerId, TopicTeamRole role) {
            members.put(topicId.value() + "/" + playerId.value(), role);
        }

        @Override
        public void deleteMember(TopicIdentifier topicId, PlayerIdentifier playerId) {
            members.remove(topicId.value() + "/" + playerId.value());
        }

        @Override
        public void deleteTeam(TopicIdentifier topicId) {
            members.keySet().removeIf(key -> key.startsWith(topicId.value() + "/"));
        }

        @Override
        public void forget(PlayerIdentifier playerId) {
            forgotten = playerId;
        }
    }
}
