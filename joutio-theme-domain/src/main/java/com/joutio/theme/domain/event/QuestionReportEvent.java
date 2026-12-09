package com.joutio.theme.domain.event;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportThreadIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.QuestionReportReasons;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.domain.model.ReportComment;
import org.jmolecules.event.types.DomainEvent;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/** Les faits du fil des signalements d'une question ({@code QuestionReportThreadAggregate}). */
public sealed interface QuestionReportEvent extends DomainEvent {

    QuestionReportThreadIdentifier threadId();

    QuestionReportIdentifier reportId();

    QuestionIdentifier questionId();

    TopicIdentifier topicId();

    record QuestionReportedEvent(
            QuestionReportThreadIdentifier threadId,
            QuestionReportIdentifier reportId,
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            PlayerIdentifier topicCreatorId,
            PlayerIdentifier reporterId,
            @Nullable GameIdentifier gameId,
            QuestionReportReasons reasons,
            @Nullable ReportComment comment,
            Language language,
            QuestionReportSnapshot snapshot,
            Instant reportedAt) implements QuestionReportEvent {
    }

    /** Signalement clos, la question corrigée : il ne compte plus pour la suspension automatique. */
    record QuestionReportResolvedEvent(
            QuestionReportThreadIdentifier threadId,
            QuestionReportIdentifier reportId,
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            @Nullable ModerationNote note,
            PlayerIdentifier resolvedBy,
            Instant resolvedAt) implements QuestionReportEvent {
    }

    /** Signalement clos sans modification : il compte toujours pour la suspension automatique. */
    record QuestionReportDismissedEvent(
            QuestionReportThreadIdentifier threadId,
            QuestionReportIdentifier reportId,
            QuestionIdentifier questionId,
            TopicIdentifier topicId,
            @Nullable ModerationNote note,
            PlayerIdentifier dismissedBy,
            Instant dismissedAt) implements QuestionReportEvent {
    }
}
