package com.joutio.theme.application.policy;

import com.joutio.theme.application.service.PlayableQuestionsCounter;
import com.joutio.theme.domain.command.QuestionReportCommand;
import com.joutio.theme.domain.command.TopicCommand;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.PlayableQuestions;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicUnpublishReason;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.QuestionReport;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.DisallowReplay;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Sous {@link PlayableQuestions#MINIMUM} questions jouables, un sujet publié est dépublié
 * ({@link TopicUnpublishReason#NOT_ENOUGH_QUESTIONS}). Passe après les read models ({@code @Order(100)}) : la question
 * qui sort est déjà comptée hors du tirage. Une question supprimée voit aussi ses signalements ouverts résolus.
 * {@link DisallowReplay} : un rejeu ne renvoie aucune commande.
 */
@Component
@Order(100)
@DisallowReplay
@ProcessingGroup("theme-projection")
public class TopicAvailabilityPolicy {

    private final TopicRepositoryPort topics;
    private final QuestionReportRepositoryPort reports;
    private final PlayableQuestionsCounter playableQuestions;
    private final CommandGateway commands;

    public TopicAvailabilityPolicy(TopicRepositoryPort topics,
                                   QuestionReportRepositoryPort reports,
                                   PlayableQuestionsCounter playableQuestions,
                                   CommandGateway commands) {
        this.topics = topics;
        this.reports = reports;
        this.playableQuestions = playableQuestions;
        this.commands = commands;
    }

    @EventHandler
    public void on(QuestionEvent.QuestionSuspendedEvent event) {
        check(event.topicId(), event.suspendedAt());
    }

    @EventHandler
    public void on(QuestionEvent.QuestionArchivedEvent event) {
        check(event.topicId(), event.archivedAt());
    }

    @EventHandler
    public void on(QuestionEvent.QuestionDeletedEvent event) {
        check(event.topicId(), event.deletedAt());
        for (QuestionReport report : reports.findByQuestionAndStatus(event.questionId(), QuestionReportStatus.OPEN)) {
            commands.send(new QuestionReportCommand.ResolveQuestionReportCommand(
                    report.threadId(),
                    report.reportId(),
                    Requester.system(),
                    new ModerationNote("QUESTION_DELETED"),
                    event.deletedAt()));
        }
    }

    private void check(TopicIdentifier topicId, Instant at) {
        boolean published = topics.findById(topicId)
                .map(topic -> topic.status() == TopicStatus.PUBLISHED)
                .orElse(false);
        if (!published) {
            return;
        }
        if (!playableQuestions.count(topicId).enough()) {
            commands.send(new TopicCommand.UnpublishTopicCommand(
                    topicId,
                    Requester.system(),
                    TopicUnpublishReason.NOT_ENOUGH_QUESTIONS,
                    at));
        }
    }
}
