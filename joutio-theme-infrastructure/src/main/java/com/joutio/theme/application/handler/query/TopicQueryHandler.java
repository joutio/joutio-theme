package com.joutio.theme.application.handler.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicRules;
import com.joutio.theme.domain.port.out.ImageReferenceRepositoryPort;
import com.joutio.theme.domain.port.out.TopicCardRepositoryPort;
import com.joutio.theme.domain.port.out.TopicModerationRepositoryPort;
import com.joutio.theme.domain.port.out.TopicPlayedGameRepositoryPort;
import com.joutio.theme.domain.port.out.TopicPopularityRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.ImageReferenceCount;
import com.joutio.theme.domain.query.StaffTopicOption;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.domain.query.TopicCard;
import com.joutio.theme.domain.query.TopicFacetCount;
import com.joutio.theme.domain.query.TopicModeration;
import com.joutio.theme.domain.query.TopicPopularity;
import com.joutio.theme.domain.query.TopicQuery;
import org.axonframework.queryhandling.QueryHandler;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/** Les sujets, leurs cartes, leur popularité et leur modération : chaque record tel qu'il est stocké. */
@Component
public class TopicQueryHandler {

    private final TopicRepositoryPort topics;
    private final TopicCardRepositoryPort cards;
    private final TopicPopularityRepositoryPort popularities;
    private final TopicModerationRepositoryPort moderations;
    private final TopicPlayedGameRepositoryPort games;
    private final ImageReferenceRepositoryPort images;

    public TopicQueryHandler(TopicRepositoryPort topics,
                             TopicCardRepositoryPort cards,
                             TopicPopularityRepositoryPort popularities,
                             TopicModerationRepositoryPort moderations,
                             TopicPlayedGameRepositoryPort games,
                             ImageReferenceRepositoryPort images) {
        this.topics = topics;
        this.cards = cards;
        this.popularities = popularities;
        this.moderations = moderations;
        this.games = games;
        this.images = images;
    }

    @QueryHandler
    public @Nullable Topic handle(TopicQuery.GetTopicQuery query) {
        return topics.findById(query.topicId()).orElse(null);
    }

    @QueryHandler
    public @Nullable TopicPopularity handle(TopicQuery.GetTopicPopularityQuery query) {
        return popularities.find(query.topicId()).orElse(null);
    }

    @QueryHandler
    public @Nullable TopicModeration handle(TopicQuery.GetTopicModerationQuery query) {
        return moderations.find(query.topicId()).orElse(null);
    }

    @QueryHandler
    public List<Topic> handle(TopicQuery.GetTopicsByMemberQuery query) {
        return topics.findByMember(query.playerId());
    }

    @QueryHandler
    public SearchResponse<Topic> handle(TopicQuery.SearchTopicsQuery query) {
        return topics.search(query.request());
    }

    @QueryHandler
    public SearchResponse<TopicCard> handle(TopicQuery.SearchTopicCardsQuery query) {
        return cards.search(query.request());
    }

    @QueryHandler
    public List<TopicFacetCount> handle(TopicQuery.GetTopicFacetsQuery query) {
        return cards.countByCategory(query.request());
    }

    /**
     * « En ce moment » : les sujets publiés les plus joués sur {@link TopicRules#TRENDING_WINDOW}, puis les plus
     * joués depuis toujours, puis par nom.
     */
    @QueryHandler
    public List<TopicCard> handle(TopicQuery.GetTrendingTopicCardsQuery query) {
        Map<TopicIdentifier, Long> recent = games.countPlayedSince(Instant.now().minus(TopicRules.TRENDING_WINDOW));
        Comparator<TopicCard> byRecentGames = Comparator.comparing(
                card -> recent.getOrDefault(card.topicId(), 0L),
                Comparator.reverseOrder());
        Comparator<TopicCard> trending = byRecentGames
                .thenComparing(TopicCard::games, Comparator.reverseOrder())
                .thenComparing(card -> card.names().getOrDefault(Language.FR, ""));
        List<TopicCard> published = new ArrayList<>(cards.findPublished());
        published.sort(trending);
        return published.subList(0, Math.min(query.limit(), published.size()));
    }

    /** Univers après univers, dans l'ordre demandé ; un univers déjà vu n'est lu qu'une fois. */
    @QueryHandler
    public List<TopicCard> handle(TopicQuery.GetRecommendedTopicsQuery query) {
        List<TopicCard> recommended = new ArrayList<>();
        for (TopicCategory category : new LinkedHashSet<>(query.categories())) {
            recommended.addAll(cards.findMostFollowed(category, query.excludedTopicIds(), query.perCategory()));
        }
        return recommended;
    }

    @QueryHandler
    public List<StaffTopicOption> handle(TopicQuery.GetStaffTopicOptionsQuery query) {
        List<Topic> all = topics.findAll();
        List<TopicIdentifier> topicIds = new ArrayList<>();
        for (Topic topic : all) {
            topicIds.add(topic.topicId());
        }
        Map<TopicIdentifier, TopicPopularity> popularity = popularities.findAll(topicIds);
        List<StaffTopicOption> options = new ArrayList<>();
        for (Topic topic : all) {
            TopicPopularity counts = popularity.getOrDefault(topic.topicId(), TopicPopularity.empty(topic.topicId()));
            options.add(StaffTopicOption.of(topic, counts));
        }
        return options;
    }

    @QueryHandler
    public List<ImageReferenceCount> handle(TopicQuery.CountImageReferencesQuery query) {
        return images.countByImageUrls(query.imageUrls());
    }
}
