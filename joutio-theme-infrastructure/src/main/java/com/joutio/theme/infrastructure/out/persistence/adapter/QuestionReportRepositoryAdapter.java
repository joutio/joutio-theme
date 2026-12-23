package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.application.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportThreadIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionReportReason;
import com.joutio.theme.domain.model.QuestionReportReasons;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.model.ReportComment;
import com.joutio.theme.domain.query.QuestionReport;
import com.joutio.theme.infrastructure.out.persistence.entity.QuestionReportJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.QuestionReportJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
@SecondaryAdapter
public class QuestionReportRepositoryAdapter implements QuestionReportRepositoryPort {

    private final QuestionReportJpaRepository reports;

    public QuestionReportRepositoryAdapter(QuestionReportJpaRepository reports) {
        this.reports = reports;
    }

    @Override
    @Transactional
    public void save(QuestionReport report) {
        QuestionReportJpaEntity entity = reports.findById(report.reportId().value())
                .orElseGet(QuestionReportJpaEntity::new);
        entity.setReportId(report.reportId().value());
        entity.setThreadId(report.threadId().value());
        entity.setQuestionId(report.questionId().value());
        entity.setTopicId(report.topicId().value());
        entity.setReporterId(report.reporterId().value());
        if (report.gameId() == null) {
            entity.setGameId(null);
        } else {
            entity.setGameId(report.gameId().value());
        }
        entity.setReasons(reasonColumns(report.reasons()));
        entity.setComment(commentColumn(report.comment()));
        entity.setLanguage(report.language().code());
        entity.setSnapshot(QuestionContentMapping.toJson(report.snapshot()));
        entity.setStatus(report.status().name());
        entity.setCreatedAt(report.createdAt());
        if (report.reviewedBy() == null) {
            entity.setReviewedBy(null);
        } else {
            entity.setReviewedBy(report.reviewedBy().value());
        }
        entity.setReviewedAt(report.reviewedAt());
        entity.setResolutionNote(ModerationNoteMapping.toColumn(report.resolutionNote()));
        entity.setVersion(report.version());
        reports.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<QuestionReport> findById(QuestionReportIdentifier reportId) {
        return reports.findById(reportId.value()).map(QuestionReportRepositoryAdapter::toReport);
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionReport> findByQuestion(QuestionIdentifier questionId) {
        return toReports(reports.findByQuestionId(questionId.value()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionReport> findByQuestionAndStatus(QuestionIdentifier questionId, QuestionReportStatus status) {
        return toReports(reports.findByQuestionIdAndStatus(questionId.value(), status.name()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionReport> findByReporter(PlayerIdentifier reporterId) {
        return toReports(reports.findByReporterId(reporterId.value()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionReport> findByQuestionSince(QuestionIdentifier questionId, Instant since) {
        return toReports(reports.findByQuestionIdAndCreatedAtGreaterThanEqual(questionId.value(), since));
    }

    @Override
    @Transactional(readOnly = true)
    public long countByStatus(QuestionReportStatus status) {
        return reports.countByStatus(status.name());
    }

    @Override
    @Transactional
    public void delete(QuestionReportIdentifier reportId) {
        reports.deleteById(reportId.value());
    }

    private static List<QuestionReport> toReports(List<QuestionReportJpaEntity> entities) {
        List<QuestionReport> result = new ArrayList<>();
        for (QuestionReportJpaEntity entity : entities) {
            result.add(toReport(entity));
        }
        return result;
    }

    private static QuestionReport toReport(QuestionReportJpaEntity entity) {
        GameIdentifier gameId = null;
        if (entity.getGameId() != null) {
            gameId = new GameIdentifier(entity.getGameId());
        }
        PlayerIdentifier reviewedBy = null;
        if (entity.getReviewedBy() != null) {
            reviewedBy = new PlayerIdentifier(entity.getReviewedBy());
        }
        return QuestionReport.builder()
                .reportId(new QuestionReportIdentifier(entity.getReportId()))
                .threadId(new QuestionReportThreadIdentifier(entity.getThreadId()))
                .questionId(new QuestionIdentifier(entity.getQuestionId()))
                .topicId(new TopicIdentifier(entity.getTopicId()))
                .reporterId(new PlayerIdentifier(entity.getReporterId()))
                .gameId(gameId)
                .reasons(reasons(entity.getReasons()))
                .comment(comment(entity.getComment()))
                .language(Language.fromCode(entity.getLanguage()))
                .snapshot(QuestionContentMapping.toSnapshot(entity.getSnapshot()))
                .status(QuestionReportStatus.valueOf(entity.getStatus()))
                .createdAt(entity.getCreatedAt())
                .reviewedBy(reviewedBy)
                .reviewedAt(entity.getReviewedAt())
                .resolutionNote(ModerationNoteMapping.toNote(entity.getResolutionNote()))
                .version(entity.getVersion())
                .build();
    }

    private static Set<String> reasonColumns(QuestionReportReasons reasons) {
        Set<String> stored = new LinkedHashSet<>();
        for (QuestionReportReason reason : reasons.values()) {
            stored.add(reason.name());
        }
        return stored;
    }

    private static QuestionReportReasons reasons(Set<String> stored) {
        Set<QuestionReportReason> reasons = EnumSet.noneOf(QuestionReportReason.class);
        for (String reason : stored) {
            reasons.add(QuestionReportReason.valueOf(reason));
        }
        return new QuestionReportReasons(reasons);
    }

    private static @Nullable String commentColumn(@Nullable ReportComment comment) {
        if (comment == null) {
            return null;
        }
        return comment.value();
    }

    private static @Nullable ReportComment comment(@Nullable String column) {
        if (column == null) {
            return null;
        }
        return new ReportComment(column);
    }
}
