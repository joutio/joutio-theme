package com.joutio.theme.domain.model;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequesterRightsTest {

    @Test
    void theSystemAccount_hasEveryRight_withoutItsCopiedStaffFact() {
        RequesterRights system = RequesterRights.of(PlayerIdentifier.system(), PlayerPlan.FREE, false);

        assertTrue(system.staff());
        assertTrue(system.permissions(null).canAddMembers());
    }

    @Test
    void aStaffAccount_managesAnyTopic() {
        RequesterRights staff = RequesterRights.of(new PlayerIdentifier("admin"), PlayerPlan.FREE, true);

        assertTrue(staff.permissions(null).canManage());
    }

    @Test
    void aPlayer_getsTheRightsOfItsRoleAndPlan() {
        RequesterRights player = RequesterRights.of(new PlayerIdentifier("u1"), PlayerPlan.FREE, false);

        assertFalse(player.permissions(TopicTeamRole.ADMIN).canManage());
        assertFalse(player.permissions(null).canContribute());
    }
}
