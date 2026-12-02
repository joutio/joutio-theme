package com.joutio.theme.domain.model;

import java.util.List;

/** Une page de cartes de sujets ({@link TopicCardResponse}). */
public record TopicCardsPage(List<TopicCardResponse> content, int page, int size, long totalElements, int totalPages) {

    public static TopicCardsPage of(TopicPage page) {
        return new TopicCardsPage(TopicCardResponse.of(page.topics()), page.page(), page.size(), page.totalElements(),
                page.totalPages());
    }
}
