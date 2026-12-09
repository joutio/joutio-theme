package com.joutio.theme.application.handler.command;

import com.joutio.theme.application.service.PlayableQuestionsCounter;
import com.joutio.theme.domain.aggregate.TopicAggregate;
import com.joutio.theme.domain.command.TopicCommand;
import com.joutio.theme.domain.model.PlayableQuestions;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.modelling.command.Repository;
import org.springframework.stereotype.Component;

/**
 * La publication et la dépublication d'un sujet : le seuil de questions jouables est une règle sur les questions,
 * comptée ici dans leur read model puis donnée à l'agrégat.
 */
@Component
public class TopicCommandHandler {

    private final Repository<TopicAggregate> topics;
    private final PlayableQuestionsCounter playableQuestions;

    public TopicCommandHandler(Repository<TopicAggregate> topics, PlayableQuestionsCounter playableQuestions) {
        this.topics = topics;
        this.playableQuestions = playableQuestions;
    }

    @CommandHandler
    public void handle(TopicCommand.PublishTopicCommand command) {
        PlayableQuestions playable = playableQuestions.count(command.topicId());
        topics.load(command.topicId().value()).execute(topic -> topic.publish(command, playable));
    }

    @CommandHandler
    public void handle(TopicCommand.UnpublishTopicCommand command) {
        PlayableQuestions playable = playableQuestions.count(command.topicId());
        topics.load(command.topicId().value()).execute(topic -> topic.unpublish(command, playable));
    }
}
