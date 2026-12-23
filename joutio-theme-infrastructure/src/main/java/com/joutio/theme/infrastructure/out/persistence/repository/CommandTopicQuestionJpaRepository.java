package com.joutio.theme.infrastructure.out.persistence.repository;

import com.joutio.theme.infrastructure.out.persistence.entity.CommandTopicQuestionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface CommandTopicQuestionJpaRepository extends JpaRepository<CommandTopicQuestionJpaEntity, String> {

    long countByTopicIdAndStatusIn(String topicId, Collection<String> statuses);

    void deleteByAuthorId(String authorId);

    void deleteByTopicIdIn(Collection<String> topicIds);
}
