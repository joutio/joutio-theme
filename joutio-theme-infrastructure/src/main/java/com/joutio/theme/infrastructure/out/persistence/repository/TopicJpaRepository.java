package com.joutio.theme.infrastructure.out.persistence.repository;

import java.util.Collection;
import java.util.List;

import com.joutio.theme.infrastructure.out.persistence.entity.TopicJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicJpaRepository extends JpaRepository<TopicJpaEntity, String> {

    List<TopicJpaEntity> findByCreatorId(String creatorId);

    List<TopicJpaEntity> findByMembersMemberId(String memberId);

    long countByCreatorIdAndStatus(String creatorId, String status);

    List<TopicJpaEntity> findByBannerUrlIn(Collection<String> bannerUrls);

    List<TopicJpaEntity> findByPictogramUrlIn(Collection<String> pictogramUrls);
}
