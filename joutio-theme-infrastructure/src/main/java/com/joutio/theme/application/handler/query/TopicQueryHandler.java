package com.joutio.theme.application.handler.query;

import com.joutio.theme.domain.model.TopicCardResponse;
import com.joutio.theme.domain.model.TopicCardsPage;
import com.joutio.theme.domain.model.TopicResponse;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.model.ImageReferenceCount;
import com.joutio.theme.domain.model.Topic;
import com.joutio.theme.domain.model.TopicFacetCount;
import com.joutio.theme.domain.model.TopicPage;
import com.joutio.theme.domain.model.TopicSort;
import com.joutio.theme.domain.port.out.ImageReferenceRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.TopicQuery;
import com.joutio.theme.domain.util.SearchText;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class TopicQueryHandler {

    private final TopicRepositoryPort topicRepositoryPort;
    private final ImageReferenceRepositoryPort imageReferenceRepositoryPort;

    public TopicQueryHandler(TopicRepositoryPort topicRepositoryPort,
                             ImageReferenceRepositoryPort imageReferenceRepositoryPort) {
        this.topicRepositoryPort = topicRepositoryPort;
        this.imageReferenceRepositoryPort = imageReferenceRepositoryPort;
    }

    /** Le sujet en ressource, {@code null} s'il n'existe pas ; ses nouvelles valeurs viennent de la projection. */
    @QueryHandler
    public TopicResponse handle(TopicQuery.GetTopicQuery query) {
        return topicRepositoryPort.findById(query.topicId()).map(TopicResponse::of).orElse(null);
    }

    @QueryHandler
    public Topic handle(TopicQuery.GetTopicByIdQuery query) {
        return topicRepositoryPort.findById(query.topicId())
                .orElseThrow(() -> new TopicProblems.TopicNotFoundProblem(query.topicId()));
    }

    @QueryHandler
    public List<TopicFacetCount> handle(TopicQuery.TopicFacetsQuery query) {
        String normalizedName = normalize(query.nameQuery());
        return topicRepositoryPort.countByCategory(normalizedName, query.followedBy());
    }

    @QueryHandler
    public TopicCardsPage handle(TopicQuery.GetTopicCardsPageQuery query) {
        return TopicCardsPage.of(topicRepositoryPort.findPage(
                normalize(query.nameQuery()),
                query.category(),
                query.followedBy(),
                query.sort() == null ? TopicSort.POPULAR : query.sort(),
                Instant.now(),
                query.page(),
                query.size()));
    }

    /** Univers après univers, dans l'ordre demandé ; un univers déjà vu n'est lu qu'une fois. */
    @QueryHandler
    public List<TopicCardResponse> handle(TopicQuery.GetRecommendedTopicsQuery query) {
        List<String> excluded = query.excludedTopicIds() == null ? List.of() : query.excludedTopicIds();
        return query.categories().stream()
                .distinct()
                .flatMap(category -> topicRepositoryPort.findMostFollowed(category, excluded, query.perCategory())
                        .stream())
                .map(TopicCardResponse::of)
                .toList();
    }

    @QueryHandler
    public TopicPage handle(TopicQuery.GetTopicsByCreatorQuery query) {
        return topicRepositoryPort.findByCreatorId(query.creatorId(), query.page(), query.size());
    }

    @QueryHandler
    public List<ImageReferenceCount> handle(TopicQuery.CountImageReferencesQuery query) {
        return imageReferenceRepositoryPort.countByImageUrls(query.imageUrls());
    }

    private static String normalize(String nameQuery) {
        return nameQuery == null || nameQuery.isBlank() ? null : SearchText.normalize(nameQuery);
    }
}
