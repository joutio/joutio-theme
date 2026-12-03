package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.event.TopicEvent;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TopicTest {

    private static final Instant AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final TopicDetails DETAILS = new TopicDetails(Map.of(Language.FR, "Cinéma"),
            Map.of(Language.FR, "Tout le cinéma"), TopicCategory.MOVIES, null, null, null, Map.of(), false);

    private final Topic created = Topic.created(new TopicEvent.TopicCreatedEvent("t1", "u1", DETAILS, AT), 0);

    @Test
    void a_new_topic_is_a_draft_led_by_its_creator() {
        assertEquals(TopicStatus.DRAFT, created.status());
        assertEquals(Map.of("u1", TopicTeamRole.CREATOR), created.members());
        assertEquals("Tout le cinéma", created.descriptionIn(Language.EN));
        assertEquals(0, created.version());
    }

    @Test
    void the_team_follows_its_events() {
        Topic withAdmin = created.apply(new TopicEvent.TopicMemberSetEvent("t1", "u2", TopicTeamRole.ADMIN, "u1",
                AT), 1);
        assertEquals(TopicTeamRole.ADMIN, withAdmin.role("u2"));
        assertEquals(1, withAdmin.version());

        Topic without = withAdmin.apply(new TopicEvent.TopicMemberRemovedEvent("t1", "u2", "u1", AT), 2);
        assertNull(without.role("u2"));
        assertEquals(Map.of("u1", TopicTeamRole.CREATOR), without.members());
    }

    @Test
    void a_closure_keeps_its_reason_until_reopened() {
        Topic closed = created.apply(new TopicEvent.TopicStatusChangedEvent("t1", TopicStatus.DRAFT, true,
                "Hors charte", "admin", AT), 1);
        assertTrue(closed.closed());
        assertEquals("Hors charte", closed.closedReason());

        Topic reopened = closed.apply(new TopicEvent.TopicStatusChangedEvent("t1", TopicStatus.DRAFT, false,
                "Hors charte", "admin", AT), 2);
        assertNull(reopened.closedReason());
    }
}
