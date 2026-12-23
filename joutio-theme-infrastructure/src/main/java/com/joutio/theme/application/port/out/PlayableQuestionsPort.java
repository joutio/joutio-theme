package com.joutio.theme.application.port.out;

import com.joutio.microservice.core.application.port.AggregatePort;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.PlayableQuestions;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** Les questions jouables d'un sujet : les approuvées de sa langue la mieux fournie, comptées dans leur read model. */
@SecondaryPort
@AggregatePort
public interface PlayableQuestionsPort {

    PlayableQuestions count(TopicIdentifier topicId);
}
