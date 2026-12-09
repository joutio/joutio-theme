package com.joutio.theme.domain.port.out;

import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.query.QuestionReportCount;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** Les signalements de chaque question, comptés ({@link QuestionReportCount}). */
@SecondaryPort
public interface QuestionReportCountRepositoryPort {

    void save(QuestionReportCount count);

    Optional<QuestionReportCount> find(QuestionIdentifier questionId);

    Map<QuestionIdentifier, QuestionReportCount> findAll(Collection<QuestionIdentifier> questionIds);

    /** Les questions du sujet avec un signalement ouvert, la plus récemment signalée d'abord. */
    List<QuestionReportCount> findOpenByTopic(TopicIdentifier topicId, int limit);

    int countOpenByTopic(TopicIdentifier topicId);

    /** Questions avec au moins un signalement ouvert, tous sujets. */
    long countOpen();

    void delete(QuestionIdentifier questionId);
}
