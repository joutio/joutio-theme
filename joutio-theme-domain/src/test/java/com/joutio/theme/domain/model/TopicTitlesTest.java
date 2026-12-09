package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.exception.TopicProblems;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Les titres personnalisés : un libellé non vide et borné par palier, une langue sans titre n'y figure pas. */
class TopicTitlesTest {

    @Test
    void title_isTrimmed() {
        assertEquals("Maréchal d'Empire", new TopicTitle("  Maréchal d'Empire  ").value());
    }

    @Test
    void title_rejectsBlankLabel() {
        assertThrows(TopicProblems.InvalidTopicTitlesProblem.class, () -> new TopicTitle("  "));
    }

    @Test
    void title_rejectsTooLongLabel() {
        String tooLong = "x".repeat(TopicTitle.MAX_LENGTH + 1);

        assertThrows(TopicProblems.InvalidTopicTitlesProblem.class, () -> new TopicTitle(tooLong));
    }

    @Test
    void titles_dropLanguagesWithoutTitle() {
        TopicTierTitles french = new TopicTierTitles(Map.of(TopicTitleTier.OR, new TopicTitle("Maréchal")));
        TopicTitles titles = new TopicTitles(Map.of(Language.FR, french, Language.EN, TopicTierTitles.NONE));

        assertEquals(Map.of(Language.FR, french), titles.values());
        assertTrue(titles.in(Language.EN).none());
    }

    @Test
    void titles_withNoTitlesRemovesTheLanguage() {
        TopicTierTitles french = new TopicTierTitles(Map.of(TopicTitleTier.OR, new TopicTitle("Maréchal")));
        TopicTitles titles = TopicTitles.NONE.with(Language.FR, french);

        assertEquals(TopicTitles.NONE, titles.with(Language.FR, TopicTierTitles.NONE));
    }
}
