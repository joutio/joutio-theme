package com.joutio.theme;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.joutio.microservice.autoconfigure.jackson.JoutioJMoleculesModule;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.model.QuestionAnswers;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionText;
import com.joutio.theme.domain.model.TopicTeam;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Les value objects voyagent comme leur valeur (bus, event store, REST), dans les deux sens. */
class ThemeJsonContractTest {

    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JoutioJMoleculesModule())
            .registerModule(new JavaTimeModule());

    @Test
    void playerIdentifier_isWrittenAndReadAsItsValue() throws Exception {
        PlayerIdentifier player = new PlayerIdentifier("p-1");

        JsonNode json = mapper.valueToTree(player);

        assertEquals("p-1", json.asText());
        assertEquals(player, mapper.treeToValue(json, PlayerIdentifier.class));
    }

    @Test
    void team_isWrittenAndReadAsRolesByPlayer() throws Exception {
        TopicTeam team = TopicTeam.createdBy(new PlayerIdentifier("p-1"))
                .with(new PlayerIdentifier("p-2"), TopicTeamRole.WRITER);

        JsonNode json = mapper.valueToTree(team);

        assertEquals("CREATOR", json.get("p-1").asText());
        assertEquals("WRITER", json.get("p-2").asText());
        assertEquals(team, mapper.treeToValue(json, TopicTeam.class));
    }

    @Test
    void contents_areWrittenAndReadByLanguage() throws Exception {
        QuestionAnswers answers = new QuestionAnswers(Map.of(
                QuestionChoice.A, "Paris",
                QuestionChoice.B, "Lyon",
                QuestionChoice.C, "Lille",
                QuestionChoice.D, "Nice"));
        QuestionContent french = new QuestionContent(Language.FR, new QuestionText("Capitale ?"), answers, null);
        QuestionContents contents = new QuestionContents(Map.of(Language.FR, french));

        JsonNode json = mapper.valueToTree(contents);

        assertEquals("Capitale ?", json.get("fr").get("text").asText());
        assertEquals("Paris", json.get("fr").get("answers").get("A").asText());
        assertEquals(contents, mapper.treeToValue(json, QuestionContents.class));
    }
}
