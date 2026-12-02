package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.model.Topic;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicFacetCount;
import com.joutio.theme.domain.model.TopicPage;
import com.joutio.theme.domain.model.TopicRules;
import com.joutio.theme.domain.model.TopicSort;
import com.joutio.theme.domain.model.TopicStatus;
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
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Component
public class TopicRepositoryAdapter implements TopicRepositoryPort {

    private final TopicJpaRepository topicJpaRepository;

    public TopicRepositoryAdapter(TopicJpaRepository topicJpaRepository) {
        this.topicJpaRepository = topicJpaRepository;
    }

    @Override
    @Transactional
    public void save(Topic topic) {
        topicJpaRepository.save(TopicEntityMapper.toEntity(topic));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Topic> findById(String topicId) {
        return topicJpaRepository.findById(topicId)
                .map(TopicEntityMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(String topicId) {
        return topicJpaRepository.existsById(topicId);
    }

    @Override
    public void deleteById(String topicId) {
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
        return TopicPage.builder()
                .topics(result.getContent().stream().map(TopicEntityMapper::toDomain).toList())
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public TopicPage findByCreatorId(String creatorId, int page, int size) {
        Page<TopicEntity> result = topicJpaRepository.findByCreatorIdOrderByUpdatedAtDesc(
                creatorId, PageRequest.of(page, size));
        return TopicPage.builder()
                .topics(result.getContent().stream().map(TopicEntityMapper::toDomain).toList())
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Topic> findMostFollowed(TopicCategory category, Collection<String> excludedTopicIds, int limit) {
        Specification<TopicEntity> filter = publishedFilter(null, category, null);
        if (!excludedTopicIds.isEmpty()) {
            filter = filter.and((root, query, cb) -> cb.not(root.get("topicId").in(excludedTopicIds)));
        }
        return topicJpaRepository.findAll(filter, PageRequest.of(0, limit, sortFor(TopicSort.POPULAR))).stream()
                .map(TopicEntityMapper::toDomain)
                .toList();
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
            // Compteur communautaire des parties jouées (`TopicGamesProjection`).
            return Sort.by(Sort.Order.desc("gamesCounter"), Sort.Order.asc("nameFr"));
        }
        if (sort == TopicSort.RECENT) {
            // Publication, ajout ou retrait d'une question jouable (`questionsChangedAt`) : un renommage, une image ou
            // l'édition d'une question ne font pas remonter le thème.
            // Pas de `nullsLast()` : Spring Data JPA (Criteria) ne gère pas la précédence des nuls ; la migration V7
            // renseigne toutes les lignes, seuls des brouillons jamais publiés restent nuls.
            return Sort.by(Sort.Order.desc("questionsChangedAt"), Sort.Order.asc("nameFr"));
        }
        return Sort.by(Sort.Order.desc("followersCounter"), Sort.Order.asc("nameFr"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Topic> findAllForAdmin() {
        return topicJpaRepository.findAll(Sort.by(Sort.Order.asc("nameFr")))
                .stream()
                .map(TopicEntityMapper::toDomain)
                .toList();
    }
}
