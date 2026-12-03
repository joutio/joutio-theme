package com.joutio.theme.domain.model;

import lombok.Builder;

import java.util.List;
import java.util.Map;

/**
 * Page du catalogue de sujets (query dédiée, sans {@code SearchRequest}).
 */
@Builder(toBuilder = true)
public record TopicPage(
        List<Topic> topics,
        /** La popularité de chaque sujet de la page qui en a une. */
        Map<String, TopicPopularity> popularities,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
