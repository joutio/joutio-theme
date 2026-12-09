package com.joutio.theme.infrastructure.out.persistence.entity;

import org.jspecify.annotations.Nullable;

import java.util.List;

/** La question telle que jouée au moment d'un signalement, telle que stockée en {@code jsonb}. */
public record QuestionReportSnapshotJson(List<QuestionContentJson> contents, String correctAnswer,
                                         @Nullable String imageUrl) {
}
