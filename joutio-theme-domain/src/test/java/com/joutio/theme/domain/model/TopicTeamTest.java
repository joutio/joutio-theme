package com.joutio.theme.domain.model;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** L'équipe d'un sujet : un seul créateur, dont le rôle ne se donne ni ne se reprend. */
class TopicTeamTest {

    private static final PlayerIdentifier CREATOR = new PlayerIdentifier("creator");
    private static final PlayerIdentifier MEMBER = new PlayerIdentifier("member");

    private final TopicTeam team = TopicTeam.createdBy(CREATOR);

    @Test
    void createdBy_holdsTheCreatorOnly() {
        assertEquals(CREATOR, team.creator());
        assertEquals(Map.of(CREATOR, TopicTeamRole.CREATOR), team.members());
    }

    @Test
    void membersAreAddedAndRemoved() {
        TopicTeam joined = team.with(MEMBER, TopicTeamRole.WRITER);

        assertEquals(TopicTeamRole.WRITER, joined.roleOf(MEMBER));
        assertNull(joined.without(MEMBER).roleOf(MEMBER));
    }

    @Test
    void creatorRole_isNeverAssignable() {
        assertFalse(team.assignable(MEMBER, TopicTeamRole.CREATOR));
        assertFalse(team.assignable(CREATOR, TopicTeamRole.ADMIN));
        assertTrue(team.assignable(MEMBER, TopicTeamRole.ADMIN));
    }

    @Test
    void aTeamHasExactlyOneCreator() {
        assertThrows(IllegalArgumentException.class, () -> new TopicTeam(Map.of(MEMBER, TopicTeamRole.WRITER)));
        assertThrows(IllegalArgumentException.class, () -> team.with(MEMBER, TopicTeamRole.CREATOR));
    }
}
