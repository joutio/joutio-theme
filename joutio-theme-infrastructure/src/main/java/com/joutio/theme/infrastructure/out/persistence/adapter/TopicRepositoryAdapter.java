package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.model.Topic;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicFacetCount;
import com.joutio.theme.domain.model.TopicPage;
import com.joutio.theme.domain.model.TopicRules;
import com.joutio.theme.domain.model.TopicSort;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.TopicPopularityRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicFollowerRefEntity;
import com.joutio.theme.infrastructure.out.persistence.mapper.TopicEntityMapper;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicJpaRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class TopicRepositoryAdapter implements TopicRepositoryPort {

    private final TopicJpaRepository topicJpaRepository;
    private final TopicPopularityRepositoryPort popularities;
    private final JdbcTemplate jdbc;

    public TopicRepositoryAdapter(TopicJpaRepository topicJpaRepository, TopicPopularityRepositoryPort popularities,
                                  JdbcTemplate jdbc) {
        this.topicJpaRepository = topicJpaRepository;
        this.popularities = popularities;
        this.jdbc = jdbc;
    }

    /** La ligne du sujet et son équipe ({@code topic_team_member}, sans le créateur, porté par la ligne). */
    @Override
    @Transactional
    public void save(Topic topic) {
        topicJpaRepository.save(TopicEntityMapper.toEntity(topic));
        jdbc.update("DELETE FROM topic_team_member WHERE topic_id = ?", topic.topicId());
        topic.members().forEach((userId, role) -> {
            if (role != TopicTeamRole.CREATOR) {
                jdbc.update("INSERT INTO topic_team_member(topic_id, user_id, role) VALUES (?, ?, ?)",
                        topic.topicId(), userId, role.name());
            }
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Topic> findById(String topicId) {
        return topicJpaRepository.findById(topicId).map(entity -> toDomain(List.of(entity)).getFirst());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(String topicId) {
        return topicJpaRepository.existsById(topicId);
    }

    @Override
    @Transactional
    public void deleteById(String topicId) {
        jdbc.update("DELETE FROM topic_team_member WHERE topic_id = ?", topicId);
        topicJpaRepository.deleteById(topicId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TopicFacetCount> countByCategory(String normalizedName, String followedBy) {
        return topicJpaRepository.countByCategory(TopicStatus.PUBLISHED, normalizedName, followedBy).stream()
                .map(row -> new TopicFacetCount((TopicCategory) row[0], ((Number) row[1]).longValue()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TopicPage findPage(String normalizedName, TopicCategory category, String followedBy, TopicSort sort,
                              Instant now, int page, int size) {
        Page<TopicEntity> result = sort == TopicSort.TRENDING
                ? topicJpaRepository.findTrending(TopicStatus.PUBLISHED, normalizedName, category, followedBy,
                        now.minus(TopicRules.TRENDING_WINDOW), PageRequest.of(page, size))
                : topicJpaRepository.findAll(publishedFilter(normalizedName, category, followedBy),
                        PageRequest.of(page, size, sortFor(sort)));
        return page(result);
    }

    private TopicPage page(Page<TopicEntity> result) {
        List<Topic> topics = toDomain(result.getContent());
        return TopicPage.builder()
                .topics(topics)
                .popularities(popularities.findAllById(topics.stream().map(Topic::topicId).toList()))
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public TopicPage findByCreatorId(String creatorId, int page, int size) {
        return page(topicJpaRepository.findByCreatorIdOrderByUpdatedAtDesc(creatorId, PageRequest.of(page, size)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Topic> findMostFollowed(TopicCategory category, Collection<String> excludedTopicIds, int limit) {
        Specification<TopicEntity> filter = publishedFilter(null, category, null);
        if (!excludedTopicIds.isEmpty()) {
            filter = filter.and((root, query, cb) -> cb.not(root.get("topicId").in(excludedTopicIds)));
        }
        return toDomain(topicJpaRepository.findAll(filter, PageRequest.of(0, limit, sortFor(TopicSort.POPULAR)))
                .getContent());
    }

    private Specification<TopicEntity> publishedFilter(String normalizedName, TopicCategory category,
                                                       String followedBy) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), TopicStatus.PUBLISHED));
            if (normalizedName != null) {
                String pattern = "%" + normalizedName + "%";
                predicates.add(cb.or(
                        cb.like(root.get("nameFrNormalized"), pattern),
                        cb.like(root.get("nameEnNormalized"), pattern)));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (followedBy != null) {
                Subquery<String> followed = query.subquery(String.class);
                Root<TopicFollowerRefEntity> follow = followed.from(TopicFollowerRefEntity.class);
                followed.select(follow.get("id").get("topicId")).where(
                        cb.equal(follow.get("id").get("userId"), followedBy),
                        cb.equal(follow.get("id").get("topicId"), root.get("topicId")));
                predicates.add(cb.exists(followed));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private Sort sortFor(TopicSort sort) {
        if (sort == TopicSort.ALPHA) {
            return Sort.by("nameFr").ascending();
        }
        if (sort == TopicSort.MOST_PLAYED) {
            // Parties créées sur le sujet (`TopicPopularityAggregate`).
            return Sort.by(Sort.Order.desc("popularity.games"), Sort.Order.asc("nameFr"));
        }
        if (sort == TopicSort.RECENT) {
            // Publication, ajout ou retrait d'une question approuvée (`TopicPopularity.freshAt`) : un renommage, une
            // image ou l'édition d'une question ne font pas remonter le sujet.
            return Sort.by(Sort.Order.desc("popularity.freshAt"), Sort.Order.asc("nameFr"));
        }
        return Sort.by(Sort.Order.desc("popularity.followers"), Sort.Order.asc("nameFr"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Topic> findAllForAdmin() {
        return toDomain(topicJpaRepository.findAll(Sort.by(Sort.Order.asc("nameFr"))));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Topic> findByMember(String userId) {
        List<String> topicIds = jdbc.queryForList("""
                SELECT t.topic_id FROM topic_entry t
                WHERE t.creator_id = ?
                   OR EXISTS (SELECT 1 FROM topic_team_member m WHERE m.topic_id = t.topic_id AND m.user_id = ?)
                ORDER BY t.updated_at DESC NULLS LAST, t.topic_id""", String.class, userId, userId);
        Map<String, TopicEntity> entities = topicJpaRepository.findAllById(topicIds).stream()
                .collect(Collectors.toMap(TopicEntity::getTopicId, entity -> entity));
        return toDomain(topicIds.stream().map(entities::get).filter(Objects::nonNull).toList());
    }

    /** Les sujets et leur équipe, lue en une requête. */
    private List<Topic> toDomain(List<TopicEntity> entities) {
        if (entities.isEmpty()) {
            return List.of();
        }
        Map<String, Map<String, TopicTeamRole>> teams = new HashMap<>();
        entities.forEach(entity -> teams.computeIfAbsent(entity.getTopicId(), _ -> new LinkedHashMap<>())
                .put(entity.getCreatorId(), TopicTeamRole.CREATOR));
        jdbc.query("SELECT topic_id, user_id, role FROM topic_team_member WHERE topic_id = ANY(?) ORDER BY user_id",
                rs -> {
                    teams.get(rs.getString(1)).putIfAbsent(rs.getString(2), TopicTeamRole.valueOf(rs.getString(3)));
                },
                (Object) entities.stream().map(TopicEntity::getTopicId).toArray(String[]::new));
        return entities.stream()
                .map(entity -> TopicEntityMapper.toDomain(entity, Map.copyOf(teams.get(entity.getTopicId()))))
                .toList();
    }
}
