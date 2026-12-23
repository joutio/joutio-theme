package com.joutio.theme.domain.model;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TopicActionRulesTest {

    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");
    private static final PlayerIdentifier CREATOR = new PlayerIdentifier("creator");
    private static final PlayerIdentifier WRITER = new PlayerIdentifier("writer");
    private static final TopicTeam TEAM = TopicTeam.createdBy(CREATOR).with(WRITER, TopicTeamRole.WRITER);

    @Test
    void aFreeCreator_managesHisDraftWithoutAddingMembers() {
        RequesterRights creator = RequesterRights.of(CREATOR, PlayerPlan.FREE, false);
        assertEquals(EnumSet.of(TopicAction.MODERATE, TopicAction.EDIT, TopicAction.PUBLISH, TopicAction.DELETE,
                        TopicAction.ADD_QUESTION, TopicAction.MANAGE_TEAM),
                actions(creator, TopicStatus.DRAFT, false, quota(PlayerPlan.FREE, 0, TopicStatus.DRAFT)));
    }

    @Test
    void aClosedDraft_cannotBePublished() {
        RequesterRights creator = RequesterRights.of(CREATOR, PlayerPlan.PREMIUM, false);
        assertEquals(false, actions(creator, TopicStatus.DRAFT, true, quota(PlayerPlan.PREMIUM, 0, TopicStatus.DRAFT))
                .contains(TopicAction.PUBLISH));
    }

    @Test
    void aFrozenPublishedTopic_canOnlyBeUnpublishedModeratedAndStaffed() {
        RequesterRights creator = RequesterRights.of(CREATOR, PlayerPlan.FREE, false);
        assertEquals(EnumSet.of(TopicAction.MODERATE, TopicAction.UNPUBLISH, TopicAction.MANAGE_TEAM),
                actions(creator, TopicStatus.PUBLISHED, false, quota(PlayerPlan.FREE, 2, TopicStatus.PUBLISHED)));
    }

    @Test
    void aWriter_onlyAddsQuestions() {
        RequesterRights writer = RequesterRights.of(WRITER, PlayerPlan.PREMIUM, false);
        assertEquals(Set.of(TopicAction.ADD_QUESTION),
                actions(writer, TopicStatus.PUBLISHED, false, quota(PlayerPlan.FREE, 1, TopicStatus.PUBLISHED)));
    }

    private static Set<TopicAction> actions(RequesterRights viewer, TopicStatus status, boolean closed,
                                            TopicQuota quota) {
        TopicPermissions permissions = viewer.permissions(TEAM.roleOf(viewer.playerId()));
        return TopicActionRules.allowed(viewer, permissions, TEAM, status, closed, quota);
    }

    private static TopicQuota quota(PlayerPlan creatorPlan, long publishedTopics, TopicStatus status) {
        return new TopicQuota(TOPIC, new CreatorQuota(CREATOR, creatorPlan, publishedTopics), status, 0);
    }
}
