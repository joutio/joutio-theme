package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.microservice.core.infrastructure.adapter.AnnotationSearchableEntity;
import com.joutio.microservice.core.infrastructure.adapter.JpaSearchAdapter;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.SearchText;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.domain.query.TopicMember;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicMemberJpaEmbeddable;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@SecondaryAdapter
public class TopicRepositoryAdapter implements TopicRepositoryPort {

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
        entity.setNames(LanguageMaps.byCode(topic.names()));
        entity.setDescriptions(LanguageMaps.byCode(topic.descriptions()));
        entity.setNameFr(topic.names().getOrDefault(Language.FR, ""));
        entity.setSearchText(searchText(topic.names()));
        entity.setCategory(topic.category().name());
        entity.setStatus(topic.status().name());
        entity.setCreatorId(topic.creatorId().value());
        entity.setUpdatedBy(topic.updatedBy().value());
        entity.setImageUrl(topic.imageUrl());
        entity.setBannerUrl(topic.bannerUrl());
        entity.setPictogramUrl(topic.pictogramUrl());
        entity.setTitles(LanguageMaps.byCode(topic.titles()));
        entity.setCreatedAt(topic.createdAt());
        entity.setUpdatedAt(topic.updatedAt());
        entity.setOfficial(topic.official());
        entity.setClosed(topic.closed());
        entity.setClosedReason(topic.closedReason());
        entity.setVersion(topic.version());
        entity.getMembers().clear();
        for (TopicMember member : topic.members()) {
            TopicMemberJpaEmbeddable stored = new TopicMemberJpaEmbeddable();
            stored.setMemberId(member.memberId().value());
            stored.setRole(member.role().name());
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
    public List<Topic> findAllById(Collection<TopicIdentifier> topicIds) {
        List<String> ids = new ArrayList<>();
        for (TopicIdentifier topicId : topicIds) {
            ids.add(topicId.value());
        }
        return toTopics(topics.findAllById(ids));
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

    static String searchText(Map<Language, String> names) {
        List<String> normalized = new ArrayList<>();
        for (String name : names.values()) {
            normalized.add(SearchText.normalize(name));
        }
        return String.join(" ", normalized);
    }

    private static List<Topic> toTopics(List<TopicJpaEntity> entities) {
        List<Topic> result = new ArrayList<>();
        for (TopicJpaEntity entity : entities) {
            result.add(toTopic(entity));
        }
        return result;
    }

    private static Topic toTopic(TopicJpaEntity entity) {
        List<TopicMember> members = new ArrayList<>();
        for (TopicMemberJpaEmbeddable member : entity.getMembers()) {
            members.add(new TopicMember(
                    new PlayerIdentifier(member.getMemberId()),
                    TopicTeamRole.valueOf(member.getRole())));
        }
        return Topic.builder()
                .topicId(new TopicIdentifier(entity.getTopicId()))
                .names(LanguageMaps.byLanguage(entity.getNames()))
                .descriptions(LanguageMaps.byLanguage(entity.getDescriptions()))
                .category(TopicCategory.valueOf(entity.getCategory()))
                .status(TopicStatus.valueOf(entity.getStatus()))
                .creatorId(new PlayerIdentifier(entity.getCreatorId()))
                .updatedBy(new PlayerIdentifier(entity.getUpdatedBy()))
                .imageUrl(entity.getImageUrl())
                .bannerUrl(entity.getBannerUrl())
                .pictogramUrl(entity.getPictogramUrl())
                .titles(LanguageMaps.byLanguage(entity.getTitles()))
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .official(entity.isOfficial())
                .closed(entity.isClosed())
                .closedReason(entity.getClosedReason())
                .members(members)
                .version(entity.getVersion())
                .build();
    }
}
