package com.joutio.theme.application.service;

import com.joutio.theme.application.port.out.PlayerRightsRepositoryPort;
import com.joutio.theme.application.port.out.QuestionRepositoryPort;
import com.joutio.theme.application.port.out.TopicModerationRepositoryPort;
import com.joutio.theme.application.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.CreatorQuota;
import com.joutio.theme.domain.model.PlayableQuestions;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.RequesterRights;
import com.joutio.theme.domain.model.TopicPermissions;
import com.joutio.theme.domain.model.TopicQuota;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.query.Question;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.domain.query.TopicModeration;
import com.joutio.theme.domain.query.WorkshopTopic;
import org.jmolecules.ddd.annotation.Service;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * L'atelier vu par un lecteur, calculé à la lecture : les règles du domaine (droits, plafonds, gel, questions
 * jouables) appliquées aux read models ({@code player_rights}, {@code topic}, {@code question}), jamais aux tables
 * côté commande. Le léger retard des projections est celui de toute lecture.
 */
@Service
@Component
public class WorkshopViews {

    private final PlayerRightsRepositoryPort rights;
    private final TopicRepositoryPort topics;
    private final QuestionRepositoryPort questions;
    private final TopicModerationRepositoryPort moderations;

    public WorkshopViews(PlayerRightsRepositoryPort rights,
                         TopicRepositoryPort topics,
                         QuestionRepositoryPort questions,
                         TopicModerationRepositoryPort moderations) {
        this.rights = rights;
        this.topics = topics;
        this.questions = questions;
        this.moderations = moderations;
    }

    public RequesterRights viewer(PlayerIdentifier viewerId) {
        return rights.rightsOf(viewerId);
    }

    /** Les droits du lecteur sur le sujet, refusés s'il n'est pas de l'équipe (staff excepté). */
    public TopicPermissions requireContributor(Topic topic, RequesterRights viewer) {
        TopicPermissions permissions = viewer.permissions(topic.team().roleOf(viewer.playerId()));
        if (!permissions.canContribute()) {
            throw new TopicProblems.TopicNotOwnerProblem(topic.topicId().value(), viewer.playerId().value());
        }
        return permissions;
    }

    /** Les droits du lecteur sur le sujet, refusés s'il ne le gère pas. */
    public TopicPermissions requireManager(Topic topic, RequesterRights viewer) {
        TopicPermissions permissions = viewer.permissions(topic.team().roleOf(viewer.playerId()));
        if (!permissions.canManage()) {
            throw new TopicProblems.TopicNotOwnerProblem(topic.topicId().value(), viewer.playerId().value());
        }
        return permissions;
    }

    public Topic requireTopic(TopicIdentifier topicId) {
        return topics.findById(topicId)
                .orElseThrow(() -> new TopicProblems.TopicNotFoundProblem(topicId.value()));
    }

    public WorkshopTopic workshopTopic(Topic topic, RequesterRights viewer) {
        TopicModeration moderation = moderations.find(topic.topicId())
                .orElseGet(() -> TopicModeration.empty(topic.topicId()));
        return WorkshopTopic.of(topic, viewer, quotaOf(topic), playableQuestionsOf(topic.topicId()), moderation);
    }

    /** Le gel du sujet pour ce lecteur : un administrateur de Joutio n'est jamais gelé. */
    public boolean frozenFor(Topic topic, RequesterRights viewer) {
        return !viewer.staff() && quotaOf(topic).frozen();
    }

    public CreatorQuota creatorQuota(PlayerIdentifier creatorId) {
        return new CreatorQuota(
                creatorId,
                rights.rightsOf(creatorId).plan(),
                topics.countByCreatorAndStatus(creatorId, TopicStatus.PUBLISHED));
    }

    private TopicQuota quotaOf(Topic topic) {
        long counted = questions.countByTopicAndStatusIn(topic.topicId(), TopicQuota.COUNTED_QUESTIONS);
        return new TopicQuota(topic.topicId(), creatorQuota(topic.team().creator()), topic.status(), counted);
    }

    private PlayableQuestions playableQuestionsOf(TopicIdentifier topicId) {
        List<QuestionContents> approved = new ArrayList<>();
        for (Question question : questions.findByTopicAndStatus(topicId, QuestionStatus.APPROVED)) {
            approved.add(question.contents());
        }
        return PlayableQuestions.among(approved);
    }
}
