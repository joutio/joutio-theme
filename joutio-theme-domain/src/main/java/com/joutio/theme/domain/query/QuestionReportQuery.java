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
     * Les questions signalées d'un sujet ({@code List<ReportedQuestion>}) : chaque question et le fil de ses
     * signalements, lue une fois. Réservée au créateur et aux administrateurs du sujet.
     */
    record GetReportedQuestionsQuery(String viewerId, String topicId) {
    }

    /**
     * Le fil des signalements d'une question ({@link com.joutio.theme.domain.model.QuestionReportThread}) pour un
     * lecteur, clé {@code lecteur:question}, puis ses événements. Réservée au créateur et aux administrateurs du sujet.
     */
    record GetQuestionReportThreadQuery(String key) {

        public static String key(String viewerId, String questionId) {
            return viewerId + ":" + questionId;
        }

        public String viewerId() {
            return key.substring(0, Math.max(key.indexOf(':'), 0));
        }

        public String questionId() {
            return key.substring(key.indexOf(':') + 1);
        }
    }
}
