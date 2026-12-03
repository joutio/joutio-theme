package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * Repository JPA pour les projections de thèmes
 */
@Repository
public interface TopicJpaRepository extends JpaRepository<TopicEntity, String>, JpaSpecificationExecutor<TopicEntity> {

    @Query("""
            select t.category, count(t)
            from TopicEntity t
            where t.status = :status
              and (:normalizedName is null or t.nameFrNormalized like concat('%', cast(:normalizedName as string), '%') or t.nameEnNormalized like concat('%', cast(:normalizedName as string), '%'))
              and (:followedBy is null or exists (select f from TopicFollowerRefEntity f where f.id.topicId = t.topicId and f.id.userId = :followedBy and f.followed = true))
            group by t.category
            """)
    List<Object[]> countByCategory(@Param("status") TopicStatus status,
                                   @Param("normalizedName") String normalizedName,
                                   @Param("followedBy") String followedBy);

    /**
     * Catalogue publié trié « En ce moment » : parties créées depuis {@code since}, puis toutes les parties, puis le
     * nom. Mêmes filtres que la page du catalogue.
     */
    @Query(value = """
            select t
            from TopicEntity t
            left join TopicPlayedGameRefEntity g on g.topicId = t.topicId and g.playedAt >= :since
            left join t.popularity p
            where t.status = :status
              and (:normalizedName is null or t.nameFrNormalized like concat('%', cast(:normalizedName as string), '%') or t.nameEnNormalized like concat('%', cast(:normalizedName as string), '%'))
              and (:category is null or t.category = :category)
              and (:followedBy is null or exists (select f from TopicFollowerRefEntity f where f.id.topicId = t.topicId and f.id.userId = :followedBy and f.followed = true))
            group by t, p.games
            order by count(g) desc, coalesce(p.games, 0) desc, t.nameFr asc
            """, countQuery = """
            select count(t)
            from TopicEntity t
            where t.status = :status
              and (:normalizedName is null or t.nameFrNormalized like concat('%', cast(:normalizedName as string), '%') or t.nameEnNormalized like concat('%', cast(:normalizedName as string), '%'))
              and (:category is null or t.category = :category)
              and (:followedBy is null or exists (select f from TopicFollowerRefEntity f where f.id.topicId = t.topicId and f.id.userId = :followedBy and f.followed = true))
            """)
    Page<TopicEntity> findTrending(@Param("status") TopicStatus status,
                                   @Param("normalizedName") String normalizedName,
                                   @Param("category") TopicCategory category,
                                   @Param("followedBy") String followedBy,
                                   @Param("since") Instant since,
                                   Pageable pageable);

    Page<TopicEntity> findByCreatorIdOrderByUpdatedAtDesc(String creatorId, Pageable pageable);

    @Query("""
            select t.imageUrl, count(t)
            from TopicEntity t
            where t.imageUrl in :urls
            group by t.imageUrl
            """)
    List<Object[]> countByImageUrlIn(@Param("urls") Collection<String> urls);

    @Query("""
            select t.bannerUrl, count(t)
            from TopicEntity t
            where t.bannerUrl in :urls
            group by t.bannerUrl
            """)
    List<Object[]> countByBannerUrlIn(@Param("urls") Collection<String> urls);

    @Query("""
            select t.pictogramUrl, count(t)
            from TopicEntity t
            where t.pictogramUrl in :urls
            group by t.pictogramUrl
            """)
    List<Object[]> countByPictogramUrlIn(@Param("urls") Collection<String> urls);
}
