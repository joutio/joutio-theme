package com.joutio.theme.infrastructure.out.persistence.repository;

import java.util.Collection;
import java.util.List;

import com.joutio.theme.infrastructure.out.persistence.entity.TopicJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface TopicJpaRepository extends JpaRepository<TopicJpaEntity, String>, JpaSpecificationExecutor<TopicJpaEntity> {

    List<TopicJpaEntity> findByCreatorId(String creatorId);

    List<TopicJpaEntity> findByMembersMemberId(String memberId);

    List<TopicJpaEntity> findByImageUrlIn(Collection<String> imageUrls);

    List<TopicJpaEntity> findByBannerUrlIn(Collection<String> bannerUrls);

    List<TopicJpaEntity> findByPictogramUrlIn(Collection<String> pictogramUrls);
}
