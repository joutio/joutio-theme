package com.joutio.theme.domain.model;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import org.jmolecules.ddd.types.ValueObject;

/**
 * La question signalée, avec son sujet et le créateur du sujet, lus côté commande ({@code QuestionReportFactsPort}) :
 * le signalement les porte pour l'inbox du créateur et la modération.
 */
public record ReportedQuestion(QuestionIdentifier questionId,
                               TopicIdentifier topicId,
                               PlayerIdentifier topicCreatorId) implements ValueObject {
}
