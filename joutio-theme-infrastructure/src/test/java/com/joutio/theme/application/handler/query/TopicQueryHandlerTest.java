package com.joutio.theme.application.handler.query;

import com.joutio.theme.domain.model.ImageReferenceCount;
import com.joutio.theme.domain.model.Topic;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicFacetCount;
import com.joutio.theme.domain.model.TopicPage;
import com.joutio.theme.domain.model.TopicFollow;
import com.joutio.theme.domain.port.out.ImageReferenceRepositoryPort;
import com.joutio.theme.domain.port.out.TopicFollowRepositoryPort;
import com.joutio.theme.domain.port.out.TopicModerationRepositoryPort;
import com.joutio.theme.domain.port.out.TopicPopularityRepositoryPort;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.TopicQuery;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TopicQueryHandlerTest {

    private final TopicRepositoryPort repository = mock(TopicRepositoryPort.class);
    private final ImageReferenceRepositoryPort imageReferenceRepository = mock(ImageReferenceRepositoryPort.class);
    private final TopicPopularityRepositoryPort popularities = mock(TopicPopularityRepositoryPort.class);
    private final TopicFollowRepositoryPort follows = mock(TopicFollowRepositoryPort.class);
    private final TopicQueryHandler handler = new TopicQueryHandler(repository, popularities,
            mock(TopicModerationRepositoryPort.class), mock(TopicTeamRepositoryPort.class), follows,
            imageReferenceRepository);

    @Test
    void topicFollow_readsThePlayerAndTheTopicFromItsKey() {
        TopicFollow follow = new TopicFollow("u1:t1", "t1", "u1", true, java.time.Instant.EPOCH, 2);
        when(follows.findById("t1", "u1")).thenReturn(java.util.Optional.of(follow));

        assertThat(handler.handle(new TopicQuery.GetTopicFollowQuery("u1:t1"))).isEqualTo(follow);
        assertThat(handler.handle(new TopicQuery.GetTopicFollowQuery("garbage"))).isNull();
    }

    @Test
    void facets_normalizes_text_and_passes_follower() {
        when(repository.countByCategory("poke", "u1"))
                .thenReturn(List.of(new TopicFacetCount(TopicCategory.GAMES, 2)));

        List<TopicFacetCount> facets = handler.handle(
                new TopicQuery.TopicFacetsQuery("  Poké  ", "u1"));

        assertThat(facets).containsExactly(new TopicFacetCount(TopicCategory.GAMES, 2));
        verify(repository).countByCategory("poke", "u1");
    }

    @Test
    void facets_treats_blank_text_as_no_filter() {
        when(repository.countByCategory(null, null)).thenReturn(List.of());

        handler.handle(new TopicQuery.TopicFacetsQuery("   ", null));

        verify(repository).countByCategory(null, null);
    }

    @Test
    void topics_by_creator_delegates_to_repository() {
        TopicPage page = TopicPage.builder()
                .topics(List.of())
                .page(0)
                .size(20)
                .totalElements(0)
                .totalPages(0)
                .build();
        when(repository.findByCreatorId("u1", 0, 20)).thenReturn(page);

        assertThat(handler.handle(new TopicQuery.GetTopicsByCreatorQuery("u1", 0, 20)))
                .isSameAs(page);
    }

    @Test
    void recommended_reads_each_category_once_in_order() {
        Topic sport = Topic.builder().topicId("s1").names(java.util.Map.of(com.joutio.microservice.core.domain.model.i18n.Language.FR, "Foot")).build();
        Topic movie = Topic.builder().topicId("m1").names(java.util.Map.of(com.joutio.microservice.core.domain.model.i18n.Language.FR, "Cinéma")).build();
        when(repository.findMostFollowed(TopicCategory.SPORTS, List.of("x"), 3)).thenReturn(List.of(sport));
        when(repository.findMostFollowed(TopicCategory.MOVIES, List.of("x"), 3)).thenReturn(List.of(movie));

        assertThat(handler.handle(new TopicQuery.GetRecommendedTopicsQuery(
                List.of(TopicCategory.SPORTS, TopicCategory.MOVIES, TopicCategory.SPORTS), List.of("x"), 3)))
                .extracting(com.joutio.theme.domain.model.TopicCardResponse::topicId)
                .containsExactly("s1", "m1");
        verify(repository).findMostFollowed(TopicCategory.SPORTS, List.of("x"), 3);
    }

    @Test
    void image_references_delegates_to_repository() {
        List<String> urls = List.of("https://media.joutio.com/joutio-media/uploads/a.jpg");
        List<ImageReferenceCount> counts = List.of(new ImageReferenceCount(urls.getFirst(), 3));
        when(imageReferenceRepository.countByImageUrls(urls)).thenReturn(counts);

        assertThat(handler.handle(new TopicQuery.CountImageReferencesQuery(urls)))
                .containsExactlyElementsOf(counts);
        verify(imageReferenceRepository).countByImageUrls(urls);
    }
}
