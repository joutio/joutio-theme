package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.microservice.core.infrastructure.adapter.AnnotationSearchableEntity;
import com.joutio.microservice.core.infrastructure.adapter.JpaSearchAdapter;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeam;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.port.out.TopicTeamPort;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicMemberJpaEmbeddable;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@SecondaryAdapter
public class TopicRepositoryAdapter implements TopicRepositoryPort, TopicTeamPort {

    private final TopicJpaRepository topics;
    private final JpaSearchAdapter<TopicJpaEntity> search;

    public TopicRepositoryAdapter(TopicJpaRepository topics) {
        this.topics = topics;
        this.search = new JpaSearchAdapter<>(topics, new AnnotationSearchableEntity(TopicJpaEntity.class));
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
        entity.setImageUrl(MediaUrlMapping.toColumn(topic.imageUrl()));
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
    public @Nullable TopicTeamRole roleOf(TopicIdentifier topicId, PlayerIdentifier playerId) {
        Optional<Topic> topic = findById(topicId);
        if (topic.isEmpty()) {
            return null;
        }
        return topic.get().team().roleOf(playerId);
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

    @Override
    @Transactional(readOnly = true)
    public List<Topic> findByCreator(PlayerIdentifier creatorId) {
        return toTopics(topics.findByCreatorId(creatorId.value()));
    }

    @Override
    @Transactional(readOnly = true)
    public SearchResponse<Topic> search(SearchRequest request) {
        return search.findAll(request).map(TopicRepositoryAdapter::toTopic);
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
                .imageUrl(MediaUrlMapping.toMediaUrl(entity.getImageUrl()))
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
