package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.microservice.core.domain.model.search.FilterOperator;
import com.joutio.microservice.core.domain.model.search.SortDirection;
import com.joutio.microservice.core.infrastructure.adapter.AnnotationSearchableEntity;
import com.joutio.microservice.core.infrastructure.adapter.JpaSearchAdapter;
import com.joutio.microservice.core.infrastructure.in.api.request.FilterRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.SortRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.application.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeam;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicMemberJpaEmbeddable;
import com.joutio.theme.infrastructure.out.persistence.entity.WorkshopTopicJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.WorkshopTopicJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@SecondaryAdapter
public class TopicRepositoryAdapter implements TopicRepositoryPort {

    private static final SortRequest RECENTLY_UPDATED_FIRST = new SortRequest("updatedAt", SortDirection.DESC);

    private final TopicJpaRepository topics;
    private final JpaSearchAdapter<WorkshopTopicJpaEntity> memberships;

    public TopicRepositoryAdapter(TopicJpaRepository topics, WorkshopTopicJpaRepository memberships) {
        this.topics = topics;
        this.memberships = new JpaSearchAdapter<>(memberships,
                new AnnotationSearchableEntity(WorkshopTopicJpaEntity.class), List.of(RECENTLY_UPDATED_FIRST));
    }

    @Override
    @Transactional
    public void save(Topic topic) {
        TopicJpaEntity entity = topics.findById(topic.topicId().value()).orElseGet(TopicJpaEntity::new);
        entity.setTopicId(topic.topicId().value());
        entity.setNames(TopicValueMapping.toColumn(topic.names()));
        entity.setDescriptions(TopicValueMapping.toColumn(topic.descriptions()));
        entity.setNameFr(topic.names().french().value());
        entity.setSearchText(TopicValueMapping.searchText(topic.names()));
        entity.setCategory(topic.category().name());
        entity.setStatus(topic.status().name());
        entity.setCreatorId(topic.creatorId().value());
        entity.setUpdatedBy(topic.updatedBy().value());
        entity.setBannerUrl(MediaUrlMapping.toColumn(topic.bannerUrl()));
        entity.setPictogramUrl(MediaUrlMapping.toColumn(topic.pictogramUrl()));
        entity.setTitles(TopicValueMapping.toColumn(topic.titles()));
        entity.setCreatedAt(topic.createdAt());
        entity.setUpdatedAt(topic.updatedAt());
        entity.setOfficial(topic.official());
        entity.setClosed(topic.closed());
        entity.setClosedReason(ModerationNoteMapping.toColumn(topic.closedReason()));
        entity.setVersion(topic.version());
        entity.getMembers().clear();
        for (Map.Entry<PlayerIdentifier, TopicTeamRole> member : topic.team().members().entrySet()) {
            TopicMemberJpaEmbeddable stored = new TopicMemberJpaEmbeddable();
            stored.setMemberId(member.getKey().value());
            stored.setRole(member.getValue().name());
            entity.getMembers().add(stored);
        }
        topics.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Topic> findById(TopicIdentifier topicId) {
        return topics.findById(topicId.value()).map(TopicRepositoryAdapter::toTopic);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Topic> findAll() {
        return toTopics(topics.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Topic> findByMember(PlayerIdentifier playerId) {
        return toTopics(topics.findByMembersMemberId(playerId.value()));
    }

    /** La page des appartenances du membre, puis ses sujets dans l'ordre de la page. */
    @Override
    @Transactional(readOnly = true)
    public SearchResponse<Topic> searchByMember(PlayerIdentifier memberId, SearchRequest request) {
        List<FilterRequest> filters = new ArrayList<>();
        if (request.filters() != null) {
            filters.addAll(request.filters());
        }
        filters.add(new FilterRequest("memberId", FilterOperator.EQUALS, memberId.value(), null, null));
        SearchResponse<WorkshopTopicJpaEntity> page = memberships.findAll(
                new SearchRequest(request.query(), filters, request.sorts(), request.page()));
        List<String> topicIds = page.content().stream().map(WorkshopTopicJpaEntity::getTopicId).toList();
        Map<String, Topic> byId = new HashMap<>();
        for (TopicJpaEntity entity : topics.findAllById(topicIds)) {
            byId.put(entity.getTopicId(), toTopic(entity));
        }
        return page.map(membership -> byId.get(membership.getTopicId()));
    }

    @Override
    @Transactional(readOnly = true)
    public long countByCreatorAndStatus(PlayerIdentifier creatorId, TopicStatus status) {
        return topics.countByCreatorIdAndStatus(creatorId.value(), status.name());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Topic> findByCreator(PlayerIdentifier creatorId) {
        return toTopics(topics.findByCreatorId(creatorId.value()));
    }

    @Override
    @Transactional
    public void delete(TopicIdentifier topicId) {
        topics.deleteById(topicId.value());
    }

    private static List<Topic> toTopics(List<TopicJpaEntity> entities) {
        List<Topic> result = new ArrayList<>();
        for (TopicJpaEntity entity : entities) {
            result.add(toTopic(entity));
        }
        return result;
    }

    private static Topic toTopic(TopicJpaEntity entity) {
        Map<PlayerIdentifier, TopicTeamRole> members = new HashMap<>();
        for (TopicMemberJpaEmbeddable member : entity.getMembers()) {
            members.put(new PlayerIdentifier(member.getMemberId()), TopicTeamRole.valueOf(member.getRole()));
        }
        return Topic.builder()
                .topicId(new TopicIdentifier(entity.getTopicId()))
                .names(TopicValueMapping.toNames(entity.getNames()))
                .descriptions(TopicValueMapping.toDescriptions(entity.getDescriptions()))
                .category(TopicCategory.valueOf(entity.getCategory()))
                .status(TopicStatus.valueOf(entity.getStatus()))
                .creatorId(new PlayerIdentifier(entity.getCreatorId()))
                .updatedBy(new PlayerIdentifier(entity.getUpdatedBy()))
                .bannerUrl(MediaUrlMapping.toMediaUrl(entity.getBannerUrl()))
                .pictogramUrl(MediaUrlMapping.toMediaUrl(entity.getPictogramUrl()))
                .titles(TopicValueMapping.toTitles(entity.getTitles()))
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .official(entity.isOfficial())
                .closed(entity.isClosed())
                .closedReason(ModerationNoteMapping.toNote(entity.getClosedReason()))
                .team(new TopicTeam(members))
                .version(entity.getVersion())
                .build();
    }
}
