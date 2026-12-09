package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.exception.MediaProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Les valeurs d'un sujet se valident elles-mêmes : nom français obligatoire, longueurs bornées. */
class TopicValuesTest {

    @Test
    void name_isTrimmedAndBounded() {
        String tooLong = "x".repeat(TopicName.MAX_LENGTH + 1);

        assertEquals("Histoire", new TopicName(" Histoire ").value());
        assertThrows(TopicProblems.TopicNameEmptyProblem.class, () -> new TopicName(" "));
        assertThrows(TopicProblems.TopicNameTooLongProblem.class, () -> new TopicName(tooLong));
    }

    @Test
    void names_requireTheFrenchName() {
        Map<Language, TopicName> english = Map.of(Language.EN, new TopicName("History"));

        assertThrows(TopicProblems.TopicNameEmptyProblem.class, () -> new TopicNames(english));
    }

    @Test
    void descriptions_withoutDescriptionRemoveTheLanguage() {
        TopicDescriptions described = TopicDescriptions.NONE.with(Language.FR, new TopicDescription("Texte"));

        assertEquals(TopicDescriptions.NONE, described.with(Language.FR, null));
    }

    @Test
    void mediaUrl_isBounded() {
        String tooLong = "x".repeat(MediaUrl.MAX_LENGTH + 1);

        assertThrows(MediaProblems.MediaUrlTooLongProblem.class, () -> new MediaUrl(tooLong));
        assertThrows(MediaProblems.MediaUrlEmptyProblem.class, () -> new MediaUrl(" "));
    }
}
