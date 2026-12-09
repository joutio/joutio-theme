package com.joutio.theme.domain.query;

import org.jmolecules.architecture.cqrs.QueryModel;

/**
 * Une question de la file des signalements d'un sujet : la question telle qu'elle est, lue avec la liste, et le fil de
 * ses signalements, suivi ensuite par sa requête.
 */
@QueryModel
public record ReportedQuestion(EditorQuestion question, QuestionReportThread thread) {
}
