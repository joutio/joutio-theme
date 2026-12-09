package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Règles des titres personnalisés (palier connu, libellé non vide et borné). */
class TopicTitlesTest {

    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic");

    @Test
    void normalizesTiersAndLabels() {
        Map<String, String> titles = TopicTitles.normalize(TOPIC, Map.of("or", "  Maréchal d'Empire  "));

        assertEquals(Map.of("OR", "Maréchal d'Empire"), titles);
    }

    @Test
    void emptyTitles_stayEmpty() {
        assertTrue(TopicTitles.normalize(TOPIC, Map.of()).isEmpty());
        assertTrue(TopicTitles.normalize(TOPIC, null).isEmpty());
    }

    @Test
    void rejectsUnknownTier() {
        TopicProblems.InvalidTopicTitlesProblem error = assertThrows(TopicProblems.InvalidTopicTitlesProblem.class,
                () -> TopicTitles.normalize(TOPIC, Map.of("GURU", "Gourou")));
        assertTrue(error.getMessage().contains("GURU"));
    }

    @Test
    void rejectsBlankLabel() {
        assertThrows(TopicProblems.InvalidTopicTitlesProblem.class,
                () -> TopicTitles.normalize(TOPIC, Map.of("PLATINE", "  ")));
    }

    @Test
    void rejectsTooLongLabel() {
        assertThrows(TopicProblems.InvalidTopicTitlesProblem.class,
                () -> TopicTitles.normalize(TOPIC, Map.of("OR", "x".repeat(TopicTitles.MAX_LABEL_LENGTH + 1))));
    }
}
