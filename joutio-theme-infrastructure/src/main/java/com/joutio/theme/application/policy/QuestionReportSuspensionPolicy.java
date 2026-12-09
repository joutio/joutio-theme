package com.joutio.theme.application.policy;

import com.joutio.theme.domain.command.QuestionCommand;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.model.QuestionAutoSuspension;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.QuestionReportRules;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.query.Question;
import com.joutio.theme.domain.query.QuestionReport;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.DisallowReplay;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Suspension automatique : au {@code threshold}-ième signaleur distinct dans la fenêtre, la question approuvée est
 * suspendue. Comptent les signalements ouverts et clos sans modification ({@link QuestionAutoSuspension}), jamais
 * avant la dernière réactivation ou restauration. Le signaleur du fait est compté à part : le résultat ne dépend pas
 * de l'ordre avec {@code QuestionReportProjection}. {@link DisallowReplay} : un rejeu ne renvoie rien ; l'agrégat
 * reste le garde-fou (statut, dernière réactivation).
 */
@Component
@DisallowReplay
@ProcessingGroup("theme-projection")
public class QuestionReportSuspensionPolicy {

    private final QuestionReportRepositoryPort reports;
    private final QuestionRepositoryPort questions;
    private final CommandGateway commands;
    private final QuestionAutoSuspension settings;

    public QuestionReportSuspensionPolicy(QuestionReportRepositoryPort reports,
                                          QuestionRepositoryPort questions,
                                          CommandGateway commands,
                                          QuestionAutoSuspension settings) {
        this.reports = reports;
        this.questions = questions;
        this.commands = commands;
        this.settings = settings;
    }

    @EventHandler
    public void on(QuestionReportEvent.QuestionReportedEvent event) {
        if (!settings.enabled()) {
            return;
        }
        Optional<Question> question = questions.findById(event.questionId());
        if (question.isEmpty() || question.get().status() != QuestionStatus.APPROVED) {
            return;
        }
        Instant since = QuestionReportRules.windowStart(
                event.reportedAt(),
                settings.window(),
                question.get().reinstatedAt(),
                question.get().restoredAt());
        Set<PlayerIdentifier> reporters = new HashSet<>();
        reporters.add(event.reporterId());
        for (QuestionReport report : reports.findByQuestionSince(event.questionId(), since)) {
            if (report.status() != QuestionReportStatus.RESOLVED) {
                reporters.add(report.reporterId());
            }
        }
        if (!QuestionReportRules.shouldSuspend(reporters.size(), settings.threshold())) {
            return;
        }
        ModerationNote note = new ModerationNote(
                reporters.size() + " signalements distincts en " + settings.windowDays() + " jour(s)");
        commands.send(new QuestionCommand.SuspendQuestionCommand(
                event.questionId(),
                Requester.system(),
                QuestionSuspensionReason.AUTO_REPORT_THRESHOLD,
                note,
                event.reportedAt(),
                event.reportedAt()));
    }
}
