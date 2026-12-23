package com.joutio.theme.application.port.out;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.query.QuestionReport;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Read model des signalements ({@link QuestionReport}), tenu par {@code QuestionReportProjection}. */
@SecondaryPort
public interface QuestionReportRepositoryPort {

    void save(QuestionReport report);

    Optional<QuestionReport> findById(QuestionReportIdentifier reportId);

    List<QuestionReport> findByQuestion(QuestionIdentifier questionId);

    List<QuestionReport> findByQuestionAndStatus(QuestionIdentifier questionId, QuestionReportStatus status);

    List<QuestionReport> findByReporter(PlayerIdentifier reporterId);

    /** Les signalements de la question déposés depuis {@code since}. */
    List<QuestionReport> findByQuestionSince(QuestionIdentifier questionId, Instant since);

    long countByStatus(QuestionReportStatus status);

    void delete(QuestionReportIdentifier reportId);
}
