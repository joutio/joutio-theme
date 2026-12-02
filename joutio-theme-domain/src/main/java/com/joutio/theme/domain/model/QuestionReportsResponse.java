package com.joutio.theme.domain.model;

import java.util.List;

/**
 * La file des signalements d'un sujet ({@link com.joutio.theme.domain.query.QuestionReportQuery.GetQuestionReportsQuery}) :
 * une entrée par question avec des signalements ouverts, du plus récent signalement au plus ancien, bornée à
 * {@link #LIMIT}. Tenue à jour par les {@link QuestionReportsEventResponse}.
 *
 * @param version compteur de la file du sujet
 */
public record QuestionReportsResponse(String topicId, List<ReportedQuestionResponse> questions, long version) {

    /** Au-delà, l'équipe traite d'abord les plus récents. */
    public static final int LIMIT = 100;
}
