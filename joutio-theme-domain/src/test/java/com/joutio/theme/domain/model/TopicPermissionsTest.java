package com.joutio.theme.domain.model;

import static org.junit.jupiter.api.Assertions.*;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import org.junit.jupiter.api.Test;

class TopicPermissionsTest {
    @Test
    void freeCreatorKeepsContentButCannotAddMembers() {
        var p = TopicPermissions.forMember(TopicTeamRole.CREATOR, PlayerPlan.FREE);
        assertTrue(p.canManage());
        assertTrue(p.canManageTeam());
        assertFalse(p.canAddMembers());
    }

    @Test
    void freeAdminHasOnlyWriterRights() {
        var p = TopicPermissions.forMember(TopicTeamRole.ADMIN, PlayerPlan.FREE);
        assertTrue(p.canContribute());
        assertFalse(p.canManage());
        assertFalse(p.canManageTeam());
    }

    @Test
    void premiumAdminCanManage() {
        assertTrue(TopicPermissions.forMember(TopicTeamRole.ADMIN, PlayerPlan.PREMIUM).canAddMembers());
    }

    @Test
    void strangerCannotContribute() {
        assertFalse(TopicPermissions.forMember(null, PlayerPlan.PREMIUM).canContribute());
    }

    @Test
    void aWriterEditsOnlyHisPendingOrRejectedQuestions() {
        var writer = new PlayerIdentifier("writer");
        var other = new PlayerIdentifier("other");
        var p = TopicPermissions.forMember(TopicTeamRole.WRITER, PlayerPlan.FREE);
        assertTrue(p.canEdit(writer, writer, QuestionStatus.REJECTED));
        assertFalse(p.canEdit(writer, writer, QuestionStatus.APPROVED));
        assertFalse(p.canEdit(writer, other, QuestionStatus.PENDING));
    }
}
