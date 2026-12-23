package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.application.port.out.CreationQuotaRepositoryPort;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandCreatorTopicJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandTopicQuestionJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandCreatorTopicJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandTopicQuestionJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** L'écriture des tables {@code cmd_*} des plafonds de création, chaque ligne par son identifiant. */
@Component
@SecondaryAdapter
public class CreationQuotaRepositoryAdapter implements CreationQuotaRepositoryPort {

    private final CommandCreatorTopicJpaRepository topics;
    private final CommandTopicQuestionJpaRepository questions;

    public CreationQuotaRepositoryAdapter(CommandCreatorTopicJpaRepository topics,
                                          CommandTopicQuestionJpaRepository questions) {
        this.topics = topics;
        this.questions = questions;
    }

    @Override
    @Transactional
    public void saveTopic(TopicIdentifier topicId, PlayerIdentifier creatorId, TopicStatus status) {
        CommandCreatorTopicJpaEntity entity = new CommandCreatorTopicJpaEntity();
        entity.setTopicId(topicId.value());
        entity.setCreatorId(creatorId.value());
        entity.setStatus(status.name());
        topics.save(entity);
    }

    @Override
    @Transactional
    public void updateTopicStatus(TopicIdentifier topicId, TopicStatus status) {
        topics.findById(topicId.value()).ifPresent(entity -> entity.setStatus(status.name()));
    }

    @Override
    @Transactional
    public void deleteTopic(TopicIdentifier topicId) {
        topics.deleteById(topicId.value());
    }

    @Override
    @Transactional
    public void saveQuestion(QuestionIdentifier questionId,
                             TopicIdentifier topicId,
                             PlayerIdentifier authorId,
                             QuestionStatus status) {
        CommandTopicQuestionJpaEntity entity = new CommandTopicQuestionJpaEntity();
        entity.setQuestionId(questionId.value());
        entity.setTopicId(topicId.value());
        entity.setAuthorId(authorId.value());
        entity.setStatus(status.name());
        questions.save(entity);
    }

    @Override
    @Transactional
    public void updateQuestionStatus(QuestionIdentifier questionId, QuestionStatus status) {
        questions.findById(questionId.value()).ifPresent(entity -> entity.setStatus(status.name()));
    }

    @Override
    @Transactional
    public void deleteQuestion(QuestionIdentifier questionId) {
        questions.deleteById(questionId.value());
    }

    @Override
    @Transactional
    public void forget(PlayerIdentifier playerId) {
        List<String> ownedTopicIds = topics.findByCreatorId(playerId.value()).stream()
                .map(CommandCreatorTopicJpaEntity::getTopicId)
                .toList();
        questions.deleteByTopicIdIn(ownedTopicIds);
        questions.deleteByAuthorId(playerId.value());
        topics.deleteAllById(ownedTopicIds);
    }
}
