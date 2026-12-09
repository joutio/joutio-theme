package com.joutio.theme.application.policy;

import com.joutio.theme.domain.command.QuestionCommand;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.query.Question;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.DisallowReplay;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

/**
 * Suppression d'un brouillon : chaque question du sujet est supprimée par sa propre commande, pour que son flux se
 * ferme aussi. {@link DisallowReplay} : un rejeu ne renvoie rien.
 */
@Component
@DisallowReplay
@ProcessingGroup("theme-projection")
public class TopicDeletionPolicy {

    private final QuestionRepositoryPort questions;
    private final CommandGateway commands;

    public TopicDeletionPolicy(QuestionRepositoryPort questions, CommandGateway commands) {
        this.questions = questions;
        this.commands = commands;
    }

    @EventHandler
    public void on(TopicEvent.TopicDeletedEvent event) {
        for (Question question : questions.findByTopic(event.topicId())) {
            commands.send(new QuestionCommand.DeleteQuestionCommand(
                    question.questionId(),
                    Requester.system(),
                    event.deletedAt()));
        }
    }
}
