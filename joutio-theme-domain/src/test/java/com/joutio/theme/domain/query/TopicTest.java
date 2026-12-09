package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicUnpublishReason;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Le sujet servi applique les faits de son agrégat. */
class TopicTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");
    private static final PlayerIdentifier CREATOR = new PlayerIdentifier("creator");
    private static final PlayerIdentifier MEMBER = new PlayerIdentifier("member");

    private final Topic created = Topic.created(new TopicEvent.TopicCreatedEvent(TOPIC, CREATOR,
            Map.of(Language.FR, "Histoire"), Map.of(), TopicCategory.HISTORY, null, null, Map.of(), false, NOW), 0);

    @Test
    void created_isADraftWithItsCreatorAsMember() {
        assertEquals(TopicStatus.DRAFT, created.status());
        assertEquals(List.of(new TopicMember(CREATOR, TopicTeamRole.CREATOR)), created.members());
        assertEquals(TopicTeamRole.CREATOR, created.roleOf(CREATOR));
    }

    @Test
    void description_nullClearsTheLanguage() {
        Topic described = created.apply(new TopicEvent.TopicDescriptionUpdatedEvent(TOPIC, Language.FR, "Texte",
                CREATOR, NOW), 1);
        Topic cleared = described.apply(new TopicEvent.TopicDescriptionUpdatedEvent(TOPIC, Language.FR, null,
                CREATOR, NOW), 2);

        assertEquals("Texte", described.descriptions().get(Language.FR));
        assertTrue(cleared.descriptions().isEmpty());
        assertEquals(2, cleared.version());
    }

    @Test
    void closeThenReopen_keepsTheDraft() {
        Topic published = created.apply(new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW), 1);
        Topic closed = published.apply(new TopicEvent.TopicClosedEvent(TOPIC, "DMCA", MEMBER, NOW), 2);
        Topic reopened = closed.apply(new TopicEvent.TopicReopenedEvent(TOPIC, MEMBER, NOW), 3);

        assertEquals(TopicStatus.DRAFT, closed.status());
        assertEquals("DMCA", closed.closedReason());
        assertFalse(reopened.closed());
        assertNull(reopened.closedReason());
        assertEquals(TopicStatus.DRAFT, reopened.status());
    }

    @Test
    void unpublish_returnsToDraft() {
        Topic published = created.apply(new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW), 1);
        Topic unpublished = published.apply(new TopicEvent.TopicUnpublishedEvent(TOPIC, CREATOR,
                TopicUnpublishReason.NOT_ENOUGH_QUESTIONS, 6, CREATOR, NOW), 2);

        assertEquals(TopicStatus.DRAFT, unpublished.status());
    }

    @Test
    void members_areAddedUpdatedAndRemoved() {
        Topic added = created.apply(new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.WRITER,
                CREATOR, NOW), 1);
        Topic promoted = added.apply(new TopicEvent.TopicMemberRoleUpdatedEvent(TOPIC, MEMBER, TopicTeamRole.ADMIN,
                CREATOR, NOW), 2);
        Topic removed = promoted.apply(new TopicEvent.TopicMemberRemovedEvent(TOPIC, MEMBER, CREATOR, NOW), 3);

        assertEquals(TopicTeamRole.ADMIN, promoted.roleOf(MEMBER));
        assertEquals(2, promoted.members().size());
        assertNull(removed.roleOf(MEMBER));
    }
}
