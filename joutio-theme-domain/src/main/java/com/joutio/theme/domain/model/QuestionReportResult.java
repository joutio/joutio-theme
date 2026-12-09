package com.joutio.theme.domain.model;

import com.joutio.theme.domain.identifier.QuestionReportIdentifier;

/** Résultat idempotent d'un signalement : son identifiant, et s'il vient d'être créé. */
public record QuestionReportResult(QuestionReportIdentifier reportId, boolean created) {
}
