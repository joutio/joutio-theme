package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportThreadIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionReportReason;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.domain.model.QuestionReportStatus;
import lombok.Builder;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Set;

/**
 * Un signalement de question, tel que l'administration de Joutio le voit (signalant compris), tenu par
 * {@code QuestionReportProjection} ({@link #apply}).
 *
 * @param version séquence du dernier fait du fil appliqué à ce signalement
 */
@QueryModel
@Builder(toBuilder = true)
public record QuestionReport(
        QuestionReportIdentifier reportId,
        QuestionReportThreadIdentifier threadId,
        QuestionIdentifier questionId,
        TopicIdentifier topicId,
        PlayerIdentifier reporterId,
        @Nullable GameIdentifier gameId,
        Set<QuestionReportReason> reasons,
        @Nullable String comment,
        Language language,
        QuestionReportSnapshot snapshot,
        QuestionReportStatus status,
        Instant createdAt,
        @Nullable PlayerIdentifier reviewedBy,
        @Nullable Instant reviewedAt,
        @Nullable String resolutionNote,
        long version
) {

    public QuestionReport {
        reasons = reasons == null ? Set.of() : Set.copyOf(reasons);
    }

    public static QuestionReport reported(QuestionReportEvent.QuestionReportedEvent event, long version) {
        return QuestionReport.builder()
                .reportId(event.reportId())
                .threadId(event.threadId())
                .questionId(event.questionId())
                .topicId(event.topicId())
                .reporterId(event.reporterId())
                .gameId(event.gameId())
                .reasons(event.reasons())
                .comment(event.comment())
                .language(event.language())
                .snapshot(event.snapshot())
                .status(QuestionReportStatus.OPEN)
                .createdAt(event.reportedAt())
                .version(version)
                .build();
    }

    /** Le signalement après {@code event}, de séquence {@code version}. */
    public QuestionReport apply(QuestionReportEvent event, long version) {
        QuestionReportBuilder next = toBuilder().version(version);
        return switch (event) {
            case QuestionReportEvent.QuestionReportedEvent reported -> reported(reported, version);
            case QuestionReportEvent.QuestionReportResolvedEvent resolved -> next
                    .status(QuestionReportStatus.RESOLVED)
                    .reviewedBy(resolved.resolvedBy())
                    .reviewedAt(resolved.resolvedAt())
                    .resolutionNote(resolved.note())
                    .build();
            case QuestionReportEvent.QuestionReportDismissedEvent dismissed -> next
                    .status(QuestionReportStatus.DISMISSED)
                    .reviewedBy(dismissed.dismissedBy())
                    .reviewedAt(dismissed.dismissedAt())
                    .resolutionNote(dismissed.note())
                    .build();
        };
    }

    public boolean open() {
        return status == QuestionReportStatus.OPEN;
    }
}
