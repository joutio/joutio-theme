package com.joutio.theme.application.aggregate;

import com.joutio.theme.application.entity.QuestionReportEntity;
import com.joutio.theme.application.port.out.QuestionReportFactsPort;
import com.joutio.theme.application.port.out.RequesterRightsPort;
import com.joutio.theme.application.port.out.TopicTeamPort;
import com.joutio.theme.domain.command.QuestionReportCommand;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.QuestionReportProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportThreadIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionReportResult;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.domain.model.ReportedGame;
import com.joutio.theme.domain.model.ReportedQuestion;
import com.joutio.theme.domain.model.RequesterRights;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventhandling.GenericEventMessage;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateCreationPolicy;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.modelling.command.CreationPolicy;
import org.axonframework.spring.stereotype.Aggregate;
import org.jmolecules.ddd.types.AggregateRoot;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Le fil des signalements d'une question, de tous les joueurs ({@link QuestionReportThreadIdentifier#of}). Un joueur
 * n'a qu'un signalement ouvert à la fois sur la question ; après sa clôture, il peut en déposer un autre.
 */
@Aggregate
public class QuestionReportThreadAggregate
        implements AggregateRoot<QuestionReportThreadAggregate, QuestionReportThreadIdentifier> {

    @AggregateIdentifier
    private QuestionReportThreadIdentifier threadId;
    private QuestionIdentifier questionId;
    private TopicIdentifier topicId;
    private final List<QuestionReportEntity> reports = new ArrayList<>();

    protected QuestionReportThreadAggregate() {
    }

    @Override
    public QuestionReportThreadIdentifier getId() {
        return threadId;
    }

    /**
     * Le signalant a joué la question dans une partie terminée : la question, son sujet et la partie sont lus côté
     * commande, le domaine juge ({@link ReportedGame#requirePlayedBy}) et le signalement fige la question telle qu'elle
     * a été jouée.
     */
    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public QuestionReportResult handle(QuestionReportCommand.ReportQuestionCommand command,
                                       QuestionReportFactsPort facts) {
        ReportedQuestion question = facts.questionOf(command.questionId());
        if (question == null) {
            throw new QuestionProblems.QuestionNotFoundProblem(command.questionId().value());
        }
        ReportedGame game = facts.gameOf(command.gameId(), command.questionId());
        if (game == null) {
            throw ReportedGame.unknown(question, command.gameId());
        }
        QuestionReportSnapshot snapshot = game.requirePlayedBy(command.reporterId(), question);
        Optional<QuestionReportEntity> open = openReportOf(command);
        if (open.isPresent()) {
            return new QuestionReportResult(open.get().getId(), false);
        }
        QuestionReportIdentifier reportId = new QuestionReportIdentifier(UUID.randomUUID().toString());
        AggregateLifecycle.apply(new QuestionReportEvent.QuestionReportedEvent(
                command.threadId(),
                reportId,
                command.questionId(),
                question.topicId(),
                question.topicCreatorId(),
                command.reporterId(),
                command.gameId(),
                command.reasons(),
                command.comment(),
                command.language(),
                snapshot,
                GenericEventMessage.clock.instant()));
        return new QuestionReportResult(reportId, true);
    }

    /** Sans effet sur un signalement déjà clos. */
    @CommandHandler
    public void handle(QuestionReportCommand.ResolveQuestionReportCommand command,
                       TopicTeamPort team,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester, team);
        QuestionReportEntity report = requireReport(command.reportId());
        if (!report.isOpen()) {
            return;
        }
        AggregateLifecycle.apply(new QuestionReportEvent.QuestionReportResolvedEvent(
                threadId,
                command.reportId(),
                questionId,
                topicId,
                command.note(),
                command.requesterId(),
                GenericEventMessage.clock.instant()));
    }


    /** Clôt d'un coup les signalements ouverts, tous datés du même instant ; sans effet s'il n'y en a aucun. */
    @CommandHandler
    public void handle(QuestionReportCommand.CloseOpenQuestionReportsCommand command,
                       TopicTeamPort team,
                       RequesterRightsPort rights) {
        RequesterRights requester = rights.rightsOf(command.requesterId());
        requireManager(requester, team);
        Instant closedAt = GenericEventMessage.clock.instant();
        for (QuestionReportIdentifier reportId : openReports()) {
            AggregateLifecycle.apply(closed(reportId, command, closedAt));
        }
    }

    @EventSourcingHandler
    void on(QuestionReportEvent.QuestionReportedEvent event) {
        threadId = event.threadId();
        questionId = event.questionId();
        topicId = event.topicId();
        reports.add(new QuestionReportEntity(event.reportId(), event.reporterId()));
    }

    @EventSourcingHandler
    void on(QuestionReportEvent.QuestionReportResolvedEvent event) {
        requireReport(event.reportId()).resolve();
    }

    @EventSourcingHandler
    void on(QuestionReportEvent.QuestionReportDismissedEvent event) {
        requireReport(event.reportId()).dismiss();
    }

    private Optional<QuestionReportEntity> openReportOf(QuestionReportCommand.ReportQuestionCommand command) {
        for (QuestionReportEntity report : reports) {
            if (report.isOpenBy(command.reporterId())) {
                return Optional.of(report);
            }
        }
        return Optional.empty();
    }

    /** Les signalements encore ouverts, copiés : les clore modifie la liste. */
    private List<QuestionReportIdentifier> openReports() {
        List<QuestionReportIdentifier> open = new ArrayList<>();
        for (QuestionReportEntity report : reports) {
            if (report.isOpen()) {
                open.add(report.getId());
            }
        }
        return open;
    }

    private QuestionReportEvent closed(QuestionReportIdentifier reportId,
                                       QuestionReportCommand.CloseOpenQuestionReportsCommand command,
                                       Instant closedAt) {
        return switch (command.outcome()) {
            case RESOLVED -> new QuestionReportEvent.QuestionReportResolvedEvent(
                    threadId, reportId, questionId, topicId, command.note(), command.requesterId(), closedAt);
            case DISMISSED -> new QuestionReportEvent.QuestionReportDismissedEvent(
                    threadId, reportId, questionId, topicId, command.note(), command.requesterId(), closedAt);
        };
    }

    private QuestionReportEntity requireReport(QuestionReportIdentifier reportId) {
        for (QuestionReportEntity report : reports) {
            if (report.getId().equals(reportId)) {
                return report;
            }
        }
        throw new QuestionReportProblems.QuestionReportNotFoundProblem(reportId.value());
    }

    private void requireManager(RequesterRights requester, TopicTeamPort team) {
        TopicTeamRole role = team.roleOf(topicId, requester.playerId());
        if (!requester.permissions(role).canManage()) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
        }
    }
}
