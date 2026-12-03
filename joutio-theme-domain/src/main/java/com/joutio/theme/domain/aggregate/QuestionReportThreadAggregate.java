package com.joutio.theme.domain.aggregate;

import com.joutio.theme.domain.command.QuestionReportCommand;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.exception.QuestionReportProblems;
import com.joutio.theme.domain.model.QuestionReportResult;
import com.joutio.theme.domain.model.QuestionReportRules;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateCreationPolicy;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.modelling.command.CreationPolicy;
import org.axonframework.spring.stereotype.Aggregate;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Le fil des signalements d'une question, de tous les joueurs.
 *
 * <p>L'identifiant est déterministe ({@link QuestionReportRules#threadId}) : tous les signalements d'une question
 * atterrissent sur le même agrégat. Un joueur n'a qu'un signalement {@code OPEN} à la fois sur la question ; après
 * clôture, il peut en déposer un nouveau, et l'historique est conservé.</p>
 */
@Aggregate
public class QuestionReportThreadAggregate {

    @AggregateIdentifier
    private String threadId;
    private String questionId;
    private String topicId;
    private final Map<String, QuestionReportStatus> reports = new HashMap<>();
    /** Le signalement ouvert de chaque joueur. */
    private final Map<String, String> openByReporter = new HashMap<>();

    protected QuestionReportThreadAggregate() {
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public QuestionReportResult handle(QuestionReportCommand.ReportQuestionCommand command) {
        String open = openByReporter.get(command.reporterId());
        if (open != null) {
            return new QuestionReportResult(open, false);
        }
        QuestionReportRules.reportViolation(command.reasons(), command.comment()).ifPresent(detail -> {
            throw new QuestionReportProblems.InvalidQuestionReportProblem(command.threadId(), detail);
        });

        String reportId = UUID.randomUUID().toString();
        AggregateLifecycle.apply(new QuestionReportEvent.QuestionReportedEvent(
                command.threadId(),
                reportId,
                command.questionId(),
                command.topicId(),
                command.topicCreatorId(),
                command.reporterId(),
                command.gameId(),
                command.reasons(),
                command.comment(),
                command.language(),
                command.snapshot(),
                command.reportedAt()));
        return new QuestionReportResult(reportId, true);
    }

    @CommandHandler
    public void handle(QuestionReportCommand.ResolveQuestionReportCommand command, TopicTeamRepositoryPort teams) {
        Requester requester = command.requester();
        TopicTeamRole role = requester.staff() ? null : teams.members(topicId).get(requester.userId());
        if (!requester.permissions(role).canManage()) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId, requester.userId());
        }
        QuestionReportStatus status = reports.get(command.reportId());
        if (status == null) {
            throw new QuestionReportProblems.QuestionReportNotFoundProblem(command.reportId());
        }
        if (status != QuestionReportStatus.OPEN) {
            return;
        }
        QuestionReportRules.noteViolation(command.note()).ifPresent(detail -> {
            throw new QuestionReportProblems.InvalidQuestionReportProblem(command.reportId(), detail);
        });

        AggregateLifecycle.apply(new QuestionReportEvent.QuestionReportReviewedEvent(
                command.threadId(),
                command.reportId(),
                questionId,
                topicId,
                command.resolution().status(),
                requester.userId(),
                command.note(),
                command.reviewedAt(),
                openByReporter.size() - 1));
    }

    @EventSourcingHandler
    public void on(QuestionReportEvent.QuestionReportedEvent event) {
        this.threadId = event.threadId();
        this.questionId = event.questionId();
        this.topicId = event.topicId();
        this.reports.put(event.reportId(), QuestionReportStatus.OPEN);
        this.openByReporter.put(event.reporterId(), event.reportId());
    }

    @EventSourcingHandler
    public void on(QuestionReportEvent.QuestionReportReviewedEvent event) {
        this.reports.put(event.reportId(), event.status());
        this.openByReporter.values().remove(event.reportId());
    }
}
