package com.joutio.theme.application.projection;

import com.joutio.identity.domain.event.UserEvent.UserAccountDeletedEvent;
import com.joutio.theme.application.port.out.CreationQuotaRepositoryPort;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.TopicStatus;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * La mini-projection côté commande des plafonds de création ({@code cmd_creator_topic}, {@code cmd_topic_question}),
 * lue par {@code CreationQuotaPort} et {@code QuestionReportFactsPort}, jamais par un {@code @QueryHandler}. Groupe
 * dédié, rejouable, avec son propre token ; seule source de ses tables. Une ligne par fait, enregistrée par son
 * identifiant : un rejeu redonne le même état.
 */
@Component
@ProcessingGroup("theme-command-quota")
public class CreationQuotaProjector {

    private final CreationQuotaRepositoryPort quota;

    public CreationQuotaProjector(CreationQuotaRepositoryPort quota) {
        this.quota = quota;
    }

    @EventHandler
    @Transactional
    public void on(UserAccountDeletedEvent event) {
        quota.forget(new PlayerIdentifier(event.userId().value()));
    }

    // ── Sujets ──

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicCreatedEvent event) {
        quota.saveTopic(event.topicId(), event.creatorId(), TopicStatus.DRAFT);
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicPublishedEvent event) {
        quota.updateTopicStatus(event.topicId(), TopicStatus.PUBLISHED);
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicUnpublishedEvent event) {
        quota.updateTopicStatus(event.topicId(), TopicStatus.DRAFT);
    }

    /** Un sujet fermé repasse en brouillon. */
    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicClosedEvent event) {
        quota.updateTopicStatus(event.topicId(), TopicStatus.DRAFT);
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicDeletedEvent event) {
        quota.deleteTopic(event.topicId());
    }

    // ── Questions ──

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionCreatedEvent event) {
        quota.saveQuestion(event.questionId(), event.topicId(), event.creatorId(), QuestionStatus.PENDING);
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionApprovedEvent event) {
        quota.updateQuestionStatus(event.questionId(), QuestionStatus.APPROVED);
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionRejectedEvent event) {
        quota.updateQuestionStatus(event.questionId(), QuestionStatus.REJECTED);
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionResubmittedEvent event) {
        quota.updateQuestionStatus(event.questionId(), QuestionStatus.PENDING);
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionSuspendedEvent event) {
        quota.updateQuestionStatus(event.questionId(), QuestionStatus.SUSPENDED);
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionReinstatedEvent event) {
        quota.updateQuestionStatus(event.questionId(), QuestionStatus.APPROVED);
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionArchivedEvent event) {
        quota.updateQuestionStatus(event.questionId(), QuestionStatus.ARCHIVED);
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionRestoredEvent event) {
        quota.updateQuestionStatus(event.questionId(), QuestionStatus.PENDING);
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionDeletedEvent event) {
        quota.deleteQuestion(event.questionId());
    }
}
