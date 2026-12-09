package com.joutio.theme.domain.query;

import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicStatus;
import org.jmolecules.architecture.cqrs.QueryModel;

/** Un sujet dans les filtres et le formulaire de création de la console. */
@QueryModel
public record StaffTopicOption(
        TopicIdentifier topicId,
        TopicNames names,
        TopicStatus status,
        int approvedQuestions,
        boolean official,
        boolean closed) {

    public static StaffTopicOption of(Topic topic, TopicPopularity popularity) {
        return new StaffTopicOption(
                topic.topicId(),
                topic.names(),
                topic.status(),
                popularity.approvedQuestions(),
                topic.official(),
                topic.closed());
    }
}
