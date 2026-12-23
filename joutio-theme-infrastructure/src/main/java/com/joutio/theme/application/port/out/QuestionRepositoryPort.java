package com.joutio.theme.application.port.out;

import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.query.EditorQuestion;
import com.joutio.theme.domain.query.Question;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Read model des questions ({@link Question}), tenu par {@code QuestionProjection}. */
@SecondaryPort
public interface QuestionRepositoryPort {

    void save(Question question);

    Optional<Question> findById(QuestionIdentifier questionId);

    List<Question> findByTopic(TopicIdentifier topicId);

    List<Question> findByTopicAndStatus(TopicIdentifier topicId, QuestionStatus status);

    List<Question> findByCreator(PlayerIdentifier creatorId);

    int countByTopicAndStatus(TopicIdentifier topicId, QuestionStatus status);

    long countByTopicAndStatusIn(TopicIdentifier topicId, Collection<QuestionStatus> statuses);

    /** La question avec ses compteurs de signalements (vue {@code question_editor}). */
    Optional<EditorQuestion> findEditorQuestion(QuestionIdentifier questionId);

    long countByStatus(QuestionStatus status);

    /**
     * Les questions de la console avec leurs compteurs de signalements. Filtres {@code text}, {@code topicId},
     * {@code status}, {@code difficulty}, {@code openReports}, {@code totalReports} ; tri par défaut
     * {@code updatedAt} décroissant.
     */
    SearchResponse<EditorQuestion> searchEditorQuestions(SearchRequest request);

    void delete(QuestionIdentifier questionId);
}
