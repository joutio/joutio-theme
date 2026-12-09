package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.microservice.core.infrastructure.adapter.AnnotationSearchableEntity;
import com.joutio.microservice.core.infrastructure.adapter.JpaSearchAdapter;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.port.out.TopicCardRepositoryPort;
import com.joutio.theme.domain.query.TopicCard;
import com.joutio.theme.domain.query.TopicFacetCount;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicCardJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicCardJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
@SecondaryAdapter
public class TopicCardRepositoryAdapter implements TopicCardRepositoryPort {

    private final TopicCardJpaRepository cards;
    private final JpaSearchAdapter<TopicCardJpaEntity> search;

    public TopicCardRepositoryAdapter(TopicCardJpaRepository cards) {
        this.cards = cards;
        this.search = new JpaSearchAdapter<>(cards, new AnnotationSearchableEntity(TopicCardJpaEntity.class));
    }

    @Override
    @Transactional(readOnly = true)
    public SearchResponse<TopicCard> search(SearchRequest request) {
        return search.findAll(request).map(TopicCardRepositoryAdapter::toCard);
    }

    /** Toutes les cartes qui répondent aux filtres, comptées par univers (la page demandée est ignorée). */
    @Override
    @Transactional(readOnly = true)
    public List<TopicFacetCount> countByCategory(SearchRequest request) {
        SearchRequest unpaged = new SearchRequest(request.filters(), List.of(), null);
        Map<TopicCategory, Long> counts = new EnumMap<>(TopicCategory.class);
        for (TopicCardJpaEntity card : search.findAll(unpaged).content()) {
            counts.merge(TopicCategory.valueOf(card.getCategory()), 1L, Long::sum);
        }
        List<TopicFacetCount> facets = new ArrayList<>();
        for (Map.Entry<TopicCategory, Long> count : counts.entrySet()) {
            facets.add(new TopicFacetCount(count.getKey(), count.getValue()));
        }
        return facets;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TopicCard> findMostFollowed(TopicCategory category, Collection<TopicIdentifier> excludedTopicIds,
                                            int limit) {
        List<TopicCard> result = new ArrayList<>();
        List<TopicCardJpaEntity> published = cards.findByStatusAndCategoryOrderByFollowersDescNameFrAsc(
                TopicStatus.PUBLISHED.name(),
                category.name());
        for (TopicCardJpaEntity card : published) {
            if (result.size() >= limit) {
                break;
            }
            if (!excludedTopicIds.contains(new TopicIdentifier(card.getTopicId()))) {
                result.add(toCard(card));
            }
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TopicCard> findPublished() {
        List<TopicCard> result = new ArrayList<>();
        for (TopicCardJpaEntity card : cards.findByStatus(TopicStatus.PUBLISHED.name())) {
            result.add(toCard(card));
        }
        return result;
    }

    private static TopicCard toCard(TopicCardJpaEntity card) {
        return new TopicCard(
                new TopicIdentifier(card.getTopicId()),
                TopicValueMapping.toNames(card.getNames()),
                TopicValueMapping.toDescriptions(card.getDescriptions()),
                TopicCategory.valueOf(card.getCategory()),
                MediaUrlMapping.toMediaUrl(card.getImageUrl()),
                MediaUrlMapping.toMediaUrl(card.getBannerUrl()),
                MediaUrlMapping.toMediaUrl(card.getPictogramUrl()),
                card.getFollowers(),
                card.getGames(),
                card.getApprovedQuestions(),
                TopicStatus.valueOf(card.getStatus()),
                card.isOfficial(),
                new PlayerIdentifier(card.getCreatorId()),
                TopicValueMapping.toTitles(card.getTitles()));
    }
}
