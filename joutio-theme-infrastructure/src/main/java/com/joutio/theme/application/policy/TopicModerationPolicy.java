package com.joutio.theme.application.policy;

import com.joutio.theme.domain.command.TopicModerationCommand;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.model.QuestionStatus;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.DisallowReplay;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

/**
 * Tient ce qui attend l'équipe d'un sujet ({@code TopicModerationAggregate}) : le statut de chaque question et ses
 * signalements ouverts. Les commandes décrivent l'état d'une question : les rejouer ne change rien.
 */
@Component
@DisallowReplay
@ProcessingGroup("theme-projection")
public class TopicModerationPolicy {

    private final CommandGateway commands;

    public TopicModerationPolicy(CommandGateway commands) {
        this.commands = commands;
    }

    @EventHandler
    public void on(QuestionEvent.QuestionCreatedEvent event) {
        commands.send(TopicModerationCommand.RecordQuestionStatusCommand.of(event.topicId(), event.questionId(),
                QuestionStatus.PENDING, event.createdAt()));
    }

    @EventHandler
    public void on(QuestionEvent.QuestionStatusChangedEvent event) {
        commands.send(TopicModerationCommand.RecordQuestionStatusCommand.of(event.topicId(), event.questionId(),
                event.status(), event.changedAt()));
    }

    @EventHandler
    public void on(QuestionEvent.QuestionDeletedEvent event) {
        commands.send(TopicModerationCommand.RecordQuestionStatusCommand.of(event.topicId(), event.questionId(),
                null, event.deletedAt()));
    }

    @EventHandler
    public void on(QuestionReportEvent.QuestionReportedEvent event) {
        commands.send(TopicModerationCommand.RecordQuestionReportsCommand.of(event.topicId(), event.questionId(),
                true, event.reportedAt()));
    }

    @EventHandler
    public void on(QuestionReportEvent.QuestionReportReviewedEvent event) {
        commands.send(TopicModerationCommand.RecordQuestionReportsCommand.of(event.topicId(), event.questionId(),
                event.openReports() > 0, event.reviewedAt()));
    }
}
