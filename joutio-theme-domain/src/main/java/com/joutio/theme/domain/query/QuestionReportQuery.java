package com.joutio.theme.domain.query;

import com.joutio.theme.domain.model.QuestionReportSort;
import com.joutio.theme.domain.model.QuestionReportSummaryFilter;


public interface QuestionReportQuery {

    record GetQuestionReportByIdQuery(String reportId) {
    }

    record GetQuestionReportsByQuestionQuery(String questionId) {
    }


    /**
     * File admin des questions signalées : {@link com.joutio.theme.domain.model.QuestionEditorPage}, une ligne par
     * question, compteurs compris.
     */
    record GetReportedQuestionPageQuery(
            QuestionReportSummaryFilter filter,
            QuestionReportSort sort,
            int page,
            int size
    ) {
    }

    record GetQuestionReportStatsQuery() {
    }

    /**
     * La file des signalements d'un sujet ({@link com.joutio.theme.domain.model.QuestionReportsResponse}) pour un
     * lecteur, clé {@code lecteur:sujet}, puis chacun de ses changements en
     * {@code EventEnvelope<QuestionReportsEventResponse>}. Réservée au créateur et aux administrateurs du sujet.
     */
    record GetQuestionReportsQuery(String key) {

        public static String key(String viewerId, String topicId) {
            return viewerId + ":" + topicId;
        }

        public String viewerId() {
            int separator = key.indexOf(':');
            return separator < 0 ? key : key.substring(0, separator);
        }

        public String topicId() {
            int separator = key.indexOf(':');
            return separator < 0 ? "" : key.substring(separator + 1);
        }
    }
}
