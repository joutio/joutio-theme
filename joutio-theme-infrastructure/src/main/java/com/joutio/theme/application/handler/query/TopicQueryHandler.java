package com.joutio.theme.application.handler.query;

import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.model.ImageReferenceCount;
import com.joutio.theme.domain.model.Topic;
import com.joutio.theme.domain.model.TopicCardResponse;
import com.joutio.theme.domain.model.TopicCardsPage;
import com.joutio.theme.domain.model.TopicFacetCount;
import com.joutio.theme.domain.model.TopicFollow;
import com.joutio.theme.domain.model.TopicModeration;
import com.joutio.theme.domain.model.TopicPage;
import com.joutio.theme.domain.model.TopicPopularity;
import com.joutio.theme.domain.model.TopicSort;
import com.joutio.theme.domain.model.TopicTeam;
import com.joutio.theme.domain.port.out.ImageReferenceRepositoryPort;
import com.joutio.theme.domain.port.out.TopicFollowRepositoryPort;
import com.joutio.theme.domain.port.out.TopicModerationRepositoryPort;
import com.joutio.theme.domain.port.out.TopicPopularityRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import com.joutio.theme.domain.query.TopicQuery;
import com.joutio.theme.domain.util.SearchText;
import org.axonframework.queryhandling.QueryHandler;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Les sujets, leur popularité, leur modération, leur équipe et leurs suivis : chaque record tel qu'il est stocké. */
@Component
public class TopicQueryHandler {

    /** Au-delà, la liste des sujets suivis s'arrête aux plus récents. */
    static final int MAX_FOLLOWED_TOPICS = 1_000;

    private final TopicRepositoryPort topicRepositoryPort;
    private final TopicPopularityRepositoryPort popularities;
    private final TopicModerationRepositoryPort moderations;
    private final TopicTeamRepositoryPort teams;
    private final TopicFollowRepositoryPort follows;
    private final ImageReferenceRepositoryPort imageReferenceRepositoryPort;

    public TopicQueryHandler(TopicRepositoryPort topicRepositoryPort, TopicPopularityRepositoryPort popularities,
                             TopicModerationRepositoryPort moderations, TopicTeamRepositoryPort teams,
                             TopicFollowRepositoryPort follows,
                             ImageReferenceRepositoryPort imageReferenceRepositoryPort) {
        this.topicRepositoryPort = topicRepositoryPort;
        this.popularities = popularities;
        this.moderations = moderations;
        this.teams = teams;
        this.follows = follows;
        this.imageReferenceRepositoryPort = imageReferenceRepositoryPort;
    }

    @QueryHandler
    public @Nullable Topic handle(TopicQuery.GetTopicQuery query) {
        return topicRepositoryPort.findById(query.topicId()).orElse(null);
    }

    @QueryHandler
    public Topic handle(TopicQuery.GetTopicByIdQuery query) {
        return topicRepositoryPort.findById(query.topicId())
                .orElseThrow(() -> new TopicProblems.TopicNotFoundProblem(query.topicId()));
    }

    @QueryHandler
    public @Nullable TopicPopularity handle(TopicQuery.GetTopicPopularityQuery query) {
        return popularities.findById(query.topicId()).orElse(null);
    }

    @QueryHandler
    public @Nullable TopicModeration handle(TopicQuery.GetTopicModerationQuery query) {
        return moderations.findById(query.topicId()).orElse(null);
    }

    @QueryHandler
    public TopicTeam handle(TopicQuery.GetTopicMembersQuery query) {
        return new TopicTeam(teams.members(query.topicId()));
    }

    @QueryHandler
    public List<Topic> handle(TopicQuery.GetTopicsByMemberQuery query) {
        return topicRepositoryPort.findByMember(query.userId());
    }

    @QueryHandler
    public List<TopicFollow> handle(TopicQuery.GetFollowedTopicsQuery query) {
        return follows.findFollowedBy(query.userId(), MAX_FOLLOWED_TOPICS);
    }

    @QueryHandler
    public @Nullable TopicFollow handle(TopicQuery.GetTopicFollowQuery query) {
        int separator = query.followId().indexOf(':');
        if (separator < 0) {
            return null;
        }
        return follows.findById(query.followId().substring(separator + 1), query.followId().substring(0, separator))
                .orElse(null);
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
        List<Topic> topics = query.categories().stream()
                .distinct()
                .flatMap(category -> topicRepositoryPort.findMostFollowed(category, excluded, query.perCategory())
                        .stream())
                .toList();
        Map<String, TopicPopularity> popularity = popularities.findAllById(topics.stream().map(Topic::topicId)
                .toList());
        return topics.stream().map(topic -> TopicCardResponse.of(topic, popularity.get(topic.topicId()))).toList();
    }

    @QueryHandler
    public TopicPage handle(TopicQuery.GetTopicsByCreatorQuery query) {
        return topicRepositoryPort.findByCreatorId(query.creatorId(), query.page(), query.size());
    }

    @QueryHandler
    public List<ImageReferenceCount> handle(TopicQuery.CountImageReferencesQuery query) {
        return imageReferenceRepositoryPort.countByImageUrls(query.imageUrls());
    }

    private static @Nullable String normalize(@Nullable String nameQuery) {
        return nameQuery == null || nameQuery.isBlank() ? null : SearchText.normalize(nameQuery);
    }
}
