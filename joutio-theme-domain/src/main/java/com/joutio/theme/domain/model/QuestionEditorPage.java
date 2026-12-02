package com.joutio.theme.domain.model;

import java.util.List;

/**
 * Page de questions vues par le staff (catalogue admin, file des questions signalées), compteurs de signalements
 * compris. Le nom du sujet se compose avec la ressource {@code topic}.
 */
public record QuestionEditorPage(
        List<QuestionEditorResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {

    public QuestionEditorPage {
        content = content == null ? List.of() : List.copyOf(content);
    }

    public static QuestionEditorPage of(List<QuestionEditorResponse> content, int page, int size, long totalElements) {
        int totalPages = size <= 0 ? 0 : (int) ((totalElements + size - 1) / size);
        return new QuestionEditorPage(content, page, size, totalElements, totalPages);
    }
}
