package com.joutio.theme.application.handler.query;

import com.joutio.microservice.core.domain.model.search.TextQuery;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.application.port.out.ImageReferenceRepositoryPort;
import com.joutio.theme.application.port.out.TopicCardRepositoryPort;
import com.joutio.theme.application.port.out.TopicPlayedGameRepositoryPort;
import com.joutio.theme.application.port.out.TopicPopularityRepositoryPort;
import com.joutio.theme.application.port.out.TopicRepositoryPort;
import com.joutio.theme.application.service.WorkshopViews;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.RequesterRights;
import com.joutio.theme.domain.model.TopicName;
import com.joutio.theme.domain.model.TopicRules;
import com.joutio.theme.domain.query.CreationQuota;
import com.joutio.theme.domain.query.ImageReferenceCount;
import com.joutio.theme.domain.query.StaffTopicOption;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.domain.query.TopicCard;
import com.joutio.theme.domain.query.TopicFacetCount;
import com.joutio.theme.domain.query.TopicPopularity;
import com.joutio.theme.domain.query.TopicQuery;
import com.joutio.theme.domain.query.WorkshopTopic;
import org.axonframework.queryhandling.QueryHandler;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Les sujets, leurs cartes, leur popularité et leur modération : chaque record tel qu'il est stocké. */
@Component
public class TopicQueryHandler {

    private final TopicRepositoryPort topics;
    private final TopicCardRepositoryPort cards;
    private final TopicPopularityRepositoryPort popularities;
    private final WorkshopViews workshops;
    private final TopicPlayedGameRepositoryPort games;
    private final ImageReferenceRepositoryPort images;

    public TopicQueryHandler(TopicRepositoryPort topics,
                             TopicCardRepositoryPort cards,
                             TopicPopularityRepositoryPort popularities,
                             WorkshopViews workshops,
                             TopicPlayedGameRepositoryPort games,
                             ImageReferenceRepositoryPort images) {
        this.topics = topics;
        this.cards = cards;
        this.popularities = popularities;
        this.workshops = workshops;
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
    public SearchResponse<WorkshopTopic> handle(TopicQuery.SearchWorkshopTopicsQuery query) {
        RequesterRights viewer = workshops.viewer(query.viewerId());
        return topics.searchByMember(query.viewerId(), query.request())
                .map(topic -> workshops.workshopTopic(topic, viewer));
    }

    /** Les sujets que le lecteur modère et qui l'attendent, du plus récemment modifié. */
    @QueryHandler
    public List<WorkshopTopic> handle(TopicQuery.GetWorkshopTodoQuery query) {
        RequesterRights viewer = workshops.viewer(query.viewerId());
        List<Topic> memberships = new ArrayList<>(topics.findByMember(query.viewerId()));
        memberships.sort(Comparator.comparing(Topic::updatedAt).reversed());
        List<WorkshopTopic> todo = new ArrayList<>();
        for (Topic topic : memberships) {
            WorkshopTopic workshop = workshops.workshopTopic(topic, viewer);
            if (workshop.todo() > 0) {
                todo.add(workshop);
            }
        }
        return todo;
    }

    @QueryHandler
    public WorkshopTopic handle(TopicQuery.GetTopicWorkshopQuery query) {
        RequesterRights viewer = workshops.viewer(query.viewerId());
        Topic topic = workshops.requireTopic(query.topicId());
        workshops.requireContributor(topic, viewer);
        return workshops.workshopTopic(topic, viewer);
    }

    @QueryHandler
    public CreationQuota handle(TopicQuery.GetCreationQuotaQuery query) {
        return CreationQuota.of(workshops.creatorQuota(query.playerId()));
    }

    /** Égalité des noms normalisés ({@link TextQuery#normalize}), dans toutes les langues des sujets publiés. */
    @QueryHandler
    public @Nullable TopicCard handle(TopicQuery.FindPublishedTopicByNameQuery query) {
        String wanted = TextQuery.normalize(query.name());
        for (TopicCard card : cards.findPublished()) {
            for (TopicName name : card.names().values().values()) {
                if (TextQuery.normalize(name.value()).equals(wanted)) {
                    return card;
                }
            }
        }
        return null;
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
                .thenComparing(card -> card.names().french().value());
        List<TopicCard> published = new ArrayList<>(cards.findPublished());
        published.sort(trending);
        return published.subList(0, Math.min(query.limit(), published.size()));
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
