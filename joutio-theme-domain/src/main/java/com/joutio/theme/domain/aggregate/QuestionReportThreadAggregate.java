package com.joutio.theme.domain.aggregate;

import com.joutio.theme.domain.command.QuestionReportCommand;
import com.joutio.theme.domain.entity.QuestionReportEntity;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.exception.QuestionReportProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportThreadIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionReportResult;
import com.joutio.theme.domain.model.QuestionReportRules;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateCreationPolicy;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.modelling.command.CreationPolicy;
import org.axonframework.spring.stereotype.Aggregate;
import org.jmolecules.ddd.types.AggregateRoot;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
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
    private final Map<QuestionReportIdentifier, QuestionReportEntity> reports = new LinkedHashMap<>();

    protected QuestionReportThreadAggregate() {
    }

    @Override
    public QuestionReportThreadIdentifier getId() {
        return threadId;
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public QuestionReportResult handle(QuestionReportCommand.ReportQuestionCommand command) {
        Optional<QuestionReportEntity> open = openReportOf(command);
        if (open.isPresent()) {
            return new QuestionReportResult(open.get().getId(), false);
        }
        requireReport(command);

        QuestionReportIdentifier reportId = new QuestionReportIdentifier(UUID.randomUUID().toString());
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

    /** Sans effet sur un signalement déjà clos. Appelée par {@code QuestionCommandHandler}, avec le rôle lu. */
    public void resolve(QuestionReportCommand.ResolveQuestionReportCommand command, @Nullable TopicTeamRole role) {
        requireManager(command.requester(), role);
        QuestionReportEntity report = requireReport(command.reportId());
        if (!report.isOpen()) {
            return;
        }
        requireNote(command.reportId(), command.note());
        AggregateLifecycle.apply(new QuestionReportEvent.QuestionReportResolvedEvent(
                threadId,
                command.reportId(),
                questionId,
                topicId,
                command.note(),
                command.requester().playerId(),
                command.resolvedAt()));
    }

    /** Sans effet sur un signalement déjà clos. Appelée par {@code QuestionCommandHandler}, avec le rôle lu. */
    public void dismiss(QuestionReportCommand.DismissQuestionReportCommand command, @Nullable TopicTeamRole role) {
        requireManager(command.requester(), role);
        QuestionReportEntity report = requireReport(command.reportId());
        if (!report.isOpen()) {
            return;
        }
        requireNote(command.reportId(), command.note());
        AggregateLifecycle.apply(new QuestionReportEvent.QuestionReportDismissedEvent(
                threadId,
                command.reportId(),
                questionId,
                topicId,
                command.note(),
                command.requester().playerId(),
                command.dismissedAt()));
    }

    /** Le sujet de la question, pour lire le rôle du demandeur dans son équipe. */
    public TopicIdentifier topicId() {
        return topicId;
    }

    @EventSourcingHandler
    void on(QuestionReportEvent.QuestionReportedEvent event) {
        threadId = event.threadId();
        questionId = event.questionId();
        topicId = event.topicId();
        reports.put(event.reportId(), new QuestionReportEntity(event.reportId(), event.reporterId()));
    }

    @EventSourcingHandler
    void on(QuestionReportEvent.QuestionReportResolvedEvent event) {
        reports.get(event.reportId()).resolve();
    }

    @EventSourcingHandler
    void on(QuestionReportEvent.QuestionReportDismissedEvent event) {
        reports.get(event.reportId()).dismiss();
    }

    private Optional<QuestionReportEntity> openReportOf(QuestionReportCommand.ReportQuestionCommand command) {
        for (QuestionReportEntity report : reports.values()) {
            if (report.isOpenBy(command.reporterId())) {
                return Optional.of(report);
            }
        }
        return Optional.empty();
    }

    private static void requireReport(QuestionReportCommand.ReportQuestionCommand command) {
        Optional<String> violation = QuestionReportRules.reportViolation(command.reasons(), command.comment());
        if (violation.isPresent()) {
            throw new QuestionReportProblems.InvalidQuestionReportProblem(
                    command.threadId().value(),
                    violation.get());
        }
    }

    private QuestionReportEntity requireReport(QuestionReportIdentifier reportId) {
        QuestionReportEntity report = reports.get(reportId);
        if (report == null) {
            throw new QuestionReportProblems.QuestionReportNotFoundProblem(reportId.value());
        }
        return report;
    }

    private void requireManager(Requester requester, @Nullable TopicTeamRole role) {
        if (!requester.permissions(role).canManage()) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId.value(), requester.playerId().value());
        }
    }

    private static void requireNote(QuestionReportIdentifier reportId, @Nullable String note) {
        Optional<String> violation = QuestionReportRules.noteViolation(note);
        if (violation.isPresent()) {
            throw new QuestionReportProblems.InvalidQuestionReportProblem(reportId.value(), violation.get());
        }
    }
}
