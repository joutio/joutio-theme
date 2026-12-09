package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.microservice.core.infrastructure.adapter.AnnotationSearchableEntity;
import com.joutio.microservice.core.infrastructure.adapter.JpaSearchAdapter;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import com.joutio.theme.domain.model.SearchText;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.query.EditorQuestion;
import com.joutio.theme.domain.query.Question;
import com.joutio.theme.domain.query.QuestionReportCount;
import com.joutio.theme.infrastructure.out.persistence.entity.QuestionColumns;
import com.joutio.theme.infrastructure.out.persistence.entity.QuestionEditorJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.QuestionJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.QuestionEditorJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.QuestionJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@SecondaryAdapter
public class QuestionRepositoryAdapter implements QuestionRepositoryPort {

    private final QuestionJpaRepository questions;
    private final JpaSearchAdapter<QuestionEditorJpaEntity> editorSearch;

    public QuestionRepositoryAdapter(QuestionJpaRepository questions, QuestionEditorJpaRepository editorQuestions) {
        this.questions = questions;
        this.editorSearch = new JpaSearchAdapter<>(editorQuestions,
                new AnnotationSearchableEntity(QuestionEditorJpaEntity.class));
    }

    @Override
    @Transactional
    public void save(Question question) {
        QuestionJpaEntity entity = questions.findById(question.questionId().value())
                .orElseGet(QuestionJpaEntity::new);
        entity.setQuestionId(question.questionId().value());
        entity.setTopicId(question.topicId().value());
        entity.setContents(new ArrayList<>(question.contents().values()));
        entity.setSearchText(searchText(question.contents().values()));
        entity.setImageUrl(question.imageUrl());
        entity.setCorrectAnswer(question.correctAnswer().name());
        entity.setStatus(question.status().name());
        entity.setDifficulty(nameOf(question.difficulty()));
        entity.setCreatorId(question.creatorId().value());
        entity.setUpdatedBy(question.updatedBy().value());
        entity.setCreatedAt(question.createdAt());
        entity.setUpdatedAt(question.updatedAt());
        entity.setRejectionReason(question.rejectionReason());
        entity.setSuspensionReason(nameOf(question.suspensionReason()));
        entity.setSuspensionNote(question.suspensionNote());
        entity.setSuspendedAt(question.suspendedAt());
        entity.setSuspendedBy(valueOf(question.suspendedBy()));
        entity.setReinstatedAt(question.reinstatedAt());
        entity.setArchiveNote(question.archiveNote());
        entity.setArchivedAt(question.archivedAt());
        entity.setArchivedBy(valueOf(question.archivedBy()));
        entity.setRestoredAt(question.restoredAt());
        entity.setVersion(question.version());
        questions.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Question> findById(QuestionIdentifier questionId) {
        return questions.findById(questionId.value()).map(QuestionRepositoryAdapter::toQuestion);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Question> findAllById(Collection<QuestionIdentifier> questionIds) {
        List<String> ids = new ArrayList<>();
        for (QuestionIdentifier questionId : questionIds) {
            ids.add(questionId.value());
        }
        return toQuestions(questions.findAllById(ids));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Question> findByTopic(TopicIdentifier topicId) {
        return toQuestions(questions.findByTopicId(topicId.value()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Question> findByTopicAndStatus(TopicIdentifier topicId, QuestionStatus status) {
        return toQuestions(questions.findByTopicIdAndStatus(topicId.value(), status.name()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Question> findByCreator(PlayerIdentifier creatorId) {
        return toQuestions(questions.findByCreatorId(creatorId.value()));
    }

    @Override
    @Transactional(readOnly = true)
    public int countByTopicAndStatus(TopicIdentifier topicId, QuestionStatus status) {
        return questions.countByTopicIdAndStatus(topicId.value(), status.name());
    }

    @Override
    @Transactional(readOnly = true)
    public long countByStatus(QuestionStatus status) {
        return questions.countByStatus(status.name());
    }

    @Override
    @Transactional(readOnly = true)
    public SearchResponse<EditorQuestion> searchEditorQuestions(SearchRequest request) {
        return editorSearch.findAll(request).map(QuestionRepositoryAdapter::toEditorQuestion);
    }

    @Override
    @Transactional
    public void delete(QuestionIdentifier questionId) {
        questions.deleteById(questionId.value());
    }

    private static String searchText(Collection<QuestionContent> contents) {
        List<String> normalized = new ArrayList<>();
        for (QuestionContent content : contents) {
            normalized.add(SearchText.normalize(content.text()));
        }
        return String.join(" ", normalized);
    }

    private static List<Question> toQuestions(List<QuestionJpaEntity> entities) {
        List<Question> result = new ArrayList<>();
        for (QuestionJpaEntity entity : entities) {
            result.add(toQuestion(entity));
        }
        return result;
    }

    private static EditorQuestion toEditorQuestion(QuestionEditorJpaEntity entity) {
        Question question = toQuestion(entity);
        QuestionReportCount reports = new QuestionReportCount(
                question.questionId(),
                question.topicId(),
                entity.getOpenReports(),
                entity.getTotalReports(),
                entity.getLastReportedAt());
        return EditorQuestion.of(question, reports);
    }

    private static Question toQuestion(QuestionColumns entity) {
        Map<Language, QuestionContent> contents = new EnumMap<>(Language.class);
        for (QuestionContent content : entity.getContents()) {
            contents.put(content.language(), content);
        }
        return Question.builder()
                .questionId(new QuestionIdentifier(entity.getQuestionId()))
                .topicId(new TopicIdentifier(entity.getTopicId()))
                .contents(contents)
                .imageUrl(entity.getImageUrl())
                .correctAnswer(QuestionChoice.valueOf(entity.getCorrectAnswer()))
                .status(QuestionStatus.valueOf(entity.getStatus()))
                .difficulty(difficulty(entity.getDifficulty()))
                .creatorId(new PlayerIdentifier(entity.getCreatorId()))
                .updatedBy(new PlayerIdentifier(entity.getUpdatedBy()))
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .rejectionReason(entity.getRejectionReason())
                .suspensionReason(suspensionReason(entity.getSuspensionReason()))
                .suspensionNote(entity.getSuspensionNote())
                .suspendedAt(entity.getSuspendedAt())
                .suspendedBy(player(entity.getSuspendedBy()))
                .reinstatedAt(entity.getReinstatedAt())
                .archiveNote(entity.getArchiveNote())
                .archivedAt(entity.getArchivedAt())
                .archivedBy(player(entity.getArchivedBy()))
                .restoredAt(entity.getRestoredAt())
                .version(entity.getVersion())
                .build();
    }

    private static String nameOf(Enum<?> value) {
        if (value == null) {
            return null;
        }
        return value.name();
    }

    private static String valueOf(PlayerIdentifier playerId) {
        if (playerId == null) {
            return null;
        }
        return playerId.value();
    }

    private static PlayerIdentifier player(String value) {
        if (value == null) {
            return null;
        }
        return new PlayerIdentifier(value);
    }

    private static QuestionDifficulty difficulty(String value) {
        if (value == null) {
            return null;
        }
        return QuestionDifficulty.valueOf(value);
    }

    private static QuestionSuspensionReason suspensionReason(String value) {
        if (value == null) {
            return null;
        }
        return QuestionSuspensionReason.valueOf(value);
    }
}
