package com.joutio.theme.domain.query;

import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Les signalements d'une question, comptés par {@code QuestionReportProjection} : la file de modération se trie et se
 * filtre dessus.
 */
@QueryModel
public record QuestionReportCount(
        QuestionIdentifier questionId,
        TopicIdentifier topicId,
        int openReports,
        int totalReports,
        @Nullable Instant lastReportedAt) {

    public static QuestionReportCount none(QuestionIdentifier questionId, TopicIdentifier topicId) {
        return new QuestionReportCount(questionId, topicId, 0, 0, null);
    }
}
