package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.PlayableQuestions;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDescription;
import com.joutio.theme.domain.model.TopicDescriptions;
import com.joutio.theme.domain.model.TopicName;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeam;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicTitles;
import com.joutio.theme.domain.model.TopicUnpublishReason;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Le sujet servi applique les faits de son agrégat. */
class TopicTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");
    private static final PlayerIdentifier CREATOR = new PlayerIdentifier("creator");
    private static final PlayerIdentifier MEMBER = new PlayerIdentifier("member");

    private final Topic created = Topic.created(new TopicEvent.TopicCreatedEvent(TOPIC, CREATOR,
            new TopicNames(Map.of(Language.FR, new TopicName("Histoire"))), TopicDescriptions.NONE, TopicCategory.HISTORY,
            null, null, TopicTitles.NONE, false, NOW), 0);

    @Test
    void created_isADraftWithItsCreatorAsMember() {
        assertEquals(TopicStatus.DRAFT, created.status());
        assertEquals(TopicTeam.createdBy(CREATOR), created.team());
    }

    @Test
    void description_nullClearsTheLanguage() {
        Topic described = created.apply(new TopicEvent.TopicDescriptionUpdatedEvent(TOPIC, Language.FR, new TopicDescription("Texte"),
                CREATOR, NOW), 1);
        Topic cleared = described.apply(new TopicEvent.TopicDescriptionUpdatedEvent(TOPIC, Language.FR, null,
                CREATOR, NOW), 2);

        assertEquals(new TopicDescription("Texte"), described.descriptions().in(Language.FR));
        assertEquals(TopicDescriptions.NONE, cleared.descriptions());
        assertEquals(2, cleared.version());
    }

    @Test
    void closeThenReopen_keepsTheDraft() {
        Topic published = created.apply(new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW), 1);
        Topic closed = published.apply(new TopicEvent.TopicClosedEvent(TOPIC, new ModerationNote("DMCA"), MEMBER, NOW), 2);
        Topic reopened = closed.apply(new TopicEvent.TopicReopenedEvent(TOPIC, MEMBER, NOW), 3);

        assertEquals(TopicStatus.DRAFT, closed.status());
        assertEquals(new ModerationNote("DMCA"), closed.closedReason());
        assertFalse(reopened.closed());
        assertNull(reopened.closedReason());
        assertEquals(TopicStatus.DRAFT, reopened.status());
    }

    @Test
    void unpublish_returnsToDraft() {
        Topic published = created.apply(new TopicEvent.TopicPublishedEvent(TOPIC, CREATOR, NOW), 1);
        Topic unpublished = published.apply(new TopicEvent.TopicUnpublishedEvent(TOPIC, CREATOR,
                TopicUnpublishReason.NOT_ENOUGH_QUESTIONS, new PlayableQuestions(6), CREATOR, NOW), 2);

        assertEquals(TopicStatus.DRAFT, unpublished.status());
    }

    @Test
    void members_areAddedUpdatedAndRemoved() {
        Topic added = created.apply(new TopicEvent.TopicMemberAddedEvent(TOPIC, MEMBER, TopicTeamRole.WRITER,
                CREATOR, NOW), 1);
        Topic promoted = added.apply(new TopicEvent.TopicMemberRoleUpdatedEvent(TOPIC, MEMBER, TopicTeamRole.ADMIN,
                CREATOR, NOW), 2);
        Topic removed = promoted.apply(new TopicEvent.TopicMemberRemovedEvent(TOPIC, MEMBER, CREATOR, NOW), 3);

        assertEquals(TopicTeamRole.ADMIN, promoted.team().roleOf(MEMBER));
        assertEquals(2, promoted.team().members().size());
        assertNull(removed.team().roleOf(MEMBER));
    }
}
