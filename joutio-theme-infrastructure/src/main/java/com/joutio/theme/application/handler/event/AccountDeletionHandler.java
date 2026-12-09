package com.joutio.theme.application.handler.event;

import com.joutio.axon.autoconfigure.erasure.AxonEventStoreErasureService;
import com.joutio.identity.domain.event.UserEvent.UserAccountDeletedEvent;
import com.joutio.theme.application.service.PlayableQuestions;
import com.joutio.theme.application.service.QuestionReportCounts;
import com.joutio.theme.application.service.TopicCounts;
import com.joutio.theme.domain.command.TopicCommand;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicRules;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicUnpublishReason;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.port.out.TopicFollowerRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.Question;
import com.joutio.theme.domain.query.QuestionReport;
import com.joutio.theme.domain.query.Topic;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Effacement des contenus du joueur à la suppression de son compte : ses sujets et toutes leurs questions, ses
 * questions dans les sujets des autres, ses signalements et ses suivis, puis leurs agrégats dans l'event store. Il
 * quitte les équipes des autres sujets ; un sujet publié qui passe sous le seuil de questions jouables est dépublié
 * ({@link TopicUnpublishReason#ACCOUNT_DELETION}, son créateur en est notifié).
 */
@Component
@ProcessingGroup("account-deletion-theme")
public class AccountDeletionHandler {

    private final TopicRepositoryPort topics;
    private final QuestionRepositoryPort questions;
    private final QuestionReportRepositoryPort reports;
    private final TopicFollowerRepositoryPort followers;
    private final QuestionReportCounts reportCounts;
    private final TopicCounts counts;
    private final PlayableQuestions playableQuestions;
    private final CommandGateway commands;
    private final AxonEventStoreErasureService eventStore;

    public AccountDeletionHandler(TopicRepositoryPort topics,
                                  QuestionRepositoryPort questions,
                                  QuestionReportRepositoryPort reports,
                                  TopicFollowerRepositoryPort followers,
                                  QuestionReportCounts reportCounts,
                                  TopicCounts counts,
                                  PlayableQuestions playableQuestions,
                                  CommandGateway commands,
                                  AxonEventStoreErasureService eventStore) {
        this.topics = topics;
        this.questions = questions;
        this.reports = reports;
        this.followers = followers;
        this.reportCounts = reportCounts;
        this.counts = counts;
        this.playableQuestions = playableQuestions;
        this.commands = commands;
        this.eventStore = eventStore;
    }

    @EventHandler
    @Transactional
    public void on(UserAccountDeletedEvent event) {
        PlayerIdentifier playerId = new PlayerIdentifier(event.userId().value());
        Instant at = event.deletedAt();
        Set<String> erased = new LinkedHashSet<>();

        Set<TopicIdentifier> ownedTopicIds = new LinkedHashSet<>();
        Map<QuestionIdentifier, Question> erasedQuestions = new LinkedHashMap<>();
        for (Topic topic : topics.findByCreator(playerId)) {
            ownedTopicIds.add(topic.topicId());
            for (Question question : questions.findByTopic(topic.topicId())) {
                erasedQuestions.put(question.questionId(), question);
            }
        }
        Set<TopicIdentifier> affectedTopicIds = new LinkedHashSet<>();
        for (Question question : questions.findByCreator(playerId)) {
            erasedQuestions.put(question.questionId(), question);
            if (!ownedTopicIds.contains(question.topicId())) {
                affectedTopicIds.add(question.topicId());
            }
        }

        for (Question question : erasedQuestions.values()) {
            for (QuestionReport report : reports.findByQuestion(question.questionId())) {
                reports.delete(report.reportId());
                erased.add(report.threadId().value());
            }
            reportCounts.recount(question.questionId(), question.topicId());
            questions.delete(question.questionId());
            erased.add(question.questionId().value());
        }
        for (QuestionReport report : reports.findByReporter(playerId)) {
            reports.delete(report.reportId());
            reportCounts.recount(report.questionId(), report.topicId());
            affectedTopicIds.add(report.topicId());
            erased.add(report.threadId().value());
        }
        for (TopicIdentifier topicId : ownedTopicIds) {
            topics.delete(topicId);
            counts.forget(topicId);
            erased.add(topicId.value());
        }
        affectedTopicIds.removeAll(ownedTopicIds);

        for (TopicIdentifier topicId : followers.removeAllOf(playerId)) {
            if (!ownedTopicIds.contains(topicId)) {
                counts.refreshPopularity(topicId, at, false);
            }
        }
        for (Topic topic : topics.findByMember(playerId)) {
            commands.send(new TopicCommand.RemoveTopicMemberCommand(topic.topicId(), Requester.system(), playerId, at));
        }
        for (TopicIdentifier topicId : affectedTopicIds) {
            counts.refreshPopularity(topicId, at, false);
            counts.refreshModeration(topicId, at);
            unpublishIfUnplayable(topicId, at);
        }
        eventStore.eraseAggregates(List.copyOf(erased));
    }

    private void unpublishIfUnplayable(TopicIdentifier topicId, Instant at) {
        boolean published = topics.findById(topicId)
                .map(topic -> topic.status() == TopicStatus.PUBLISHED)
                .orElse(false);
        if (published && playableQuestions.count(topicId) < TopicRules.MIN_QUESTIONS_TO_PUBLISH) {
            commands.send(new TopicCommand.UnpublishTopicCommand(
                    topicId,
                    Requester.system(),
                    TopicUnpublishReason.ACCOUNT_DELETION,
                    at));
        }
    }
}
