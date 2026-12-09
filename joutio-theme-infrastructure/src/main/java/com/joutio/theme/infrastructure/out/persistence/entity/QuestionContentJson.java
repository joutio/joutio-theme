package com.joutio.theme.infrastructure.out.persistence.entity;

import org.jspecify.annotations.Nullable;

import java.util.Map;

/** Le contenu d'une question dans une langue, tel que stocké en {@code jsonb} ; réponses par lettre de choix. */
public record QuestionContentJson(String language, String text, Map<String, String> answers,
                                  @Nullable String imageAlt) {
}
