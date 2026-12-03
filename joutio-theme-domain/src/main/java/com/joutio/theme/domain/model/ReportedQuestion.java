package com.joutio.theme.domain.model;

/**
 * Une question de la file des signalements d'un sujet : la question telle qu'elle est, lue avec la liste, et le fil de
 * ses signalements, suivi ensuite par sa requête.
 */
public record ReportedQuestion(QuestionEditorResponse question, QuestionReportThread thread) {
}
