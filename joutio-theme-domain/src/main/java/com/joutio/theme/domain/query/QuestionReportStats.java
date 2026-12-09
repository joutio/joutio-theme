package com.joutio.theme.domain.query;

import org.jmolecules.architecture.cqrs.QueryModel;

/** Compteurs globaux de modération de la console. */
@QueryModel
public record QuestionReportStats(long openReports, long reportedQuestions, long suspendedQuestions,
                                  long archivedQuestions) {
}
