package com.joutio.theme.domain.query;

import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionReportStatus;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Le fil des signalements d'une question, vu par l'équipe du sujet : jamais l'identité des signalants.
 *
 * @param reports tous les signalements de la question, ouverts et clos, du plus récent au plus ancien
 * @param version séquence du dernier fait du fil appliqué
 */
@QueryModel
public record QuestionReportThread(QuestionIdentifier questionId, TopicIdentifier topicId,
                                   List<TeamQuestionReport> reports, long version) {

    public QuestionReportThread {
        reports = List.copyOf(reports);
    }

    /** Le fil formé par les signalements de la question, {@code null} sans signalement. */
    public static @Nullable QuestionReportThread of(List<QuestionReport> reports) {
        if (reports.isEmpty()) {
            return null;
        }
        List<QuestionReport> sorted = new ArrayList<>(reports);
        sorted.sort(TeamQuestionReport.newestFirst());
        List<TeamQuestionReport> seen = new ArrayList<>();
        long version = 0;
        for (QuestionReport report : sorted) {
            seen.add(TeamQuestionReport.of(report));
            version = Math.max(version, report.version());
        }
        QuestionReport first = sorted.getFirst();
        return new QuestionReportThread(first.questionId(), first.topicId(), seen, version);
    }

    /** Au moins un signalement ouvert : la question est dans la file de l'équipe. */
    public boolean open() {
        for (TeamQuestionReport report : reports) {
            if (report.status() == QuestionReportStatus.OPEN) {
                return true;
            }
        }
        return false;
    }
}
