package com.joutio.theme.domain.command;

import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicPatch;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.microservice.core.domain.model.i18n.Language;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.util.Map;

/**
 * Commandes d'un sujet. Les droits sont vérifiés par {@code TopicAggregate} depuis le {@link Requester} (rôle dans
 * l'équipe, Premium préparé par l'appelant) ; les commandes du système passent {@link Requester#system()}.
 */
public interface TopicCommand {
    String topicId();

    /** Crée un brouillon ; {@code official} n'est accepté que d'un administrateur de Joutio. */
    record CreateTopicCommand(
            @TargetAggregateIdentifier String topicId,
            Requester requester,
            Map<Language, String> names,
            Map<Language, String> descriptions,
            TopicCategory category,
            String imageUrl,
            String pictogramUrl,
            Map<Language, Map<String, String>> titles,
            boolean official)
            implements TopicCommand {}

    /** Modifie nom, descriptions, univers, visuels ou titres (gestionnaire du sujet). */
    record EditTopicCommand(@TargetAggregateIdentifier String topicId, Requester requester, TopicPatch patch)
            implements TopicCommand {}

    /** Pose ou retire le badge « Officiel » (administrateur de Joutio). */
    record SetTopicOfficialCommand(@TargetAggregateIdentifier String topicId, Requester requester, boolean official)
            implements TopicCommand {}

    /** Publie le brouillon : 7 questions approuvées dans une même langue (gestionnaire du sujet). */
    record PublishTopicCommand(@TargetAggregateIdentifier String topicId, Requester requester)
            implements TopicCommand {}

    /**
     * Repasse le sujet publié en brouillon : à la demande d'un gestionnaire, ou du système (questions jouables sous le
     * seuil, suppression d'un compte). Sans effet sur un brouillon.
     */
    record DraftTopicCommand(@TargetAggregateIdentifier String topicId, Requester requester, String reason)
            implements TopicCommand {}

    /** Ferme le sujet sur notification (administrateur de Joutio) : brouillon, publication bloquée. */
    record CloseTopicCommand(@TargetAggregateIdentifier String topicId, Requester requester, String reason)
            implements TopicCommand {}

    /** Rouvre un sujet fermé (administrateur de Joutio) ; il reste brouillon. */
    record ReopenTopicCommand(@TargetAggregateIdentifier String topicId, Requester requester)
            implements TopicCommand {}

    /** Supprime un brouillon (créateur). */
    record DeleteTopicCommand(@TargetAggregateIdentifier String topicId, Requester requester)
            implements TopicCommand {}

    /**
     * Ajoute un membre ou change son rôle (gestionnaire Premium) ; {@code memberPremium} : le Premium du membre, requis
     * pour le rôle {@code ADMIN}.
     */
    record SetTopicMemberCommand(
            @TargetAggregateIdentifier String topicId,
            Requester requester,
            String userId,
            TopicTeamRole role,
            boolean memberPremium)
            implements TopicCommand {}

    /** Retire un membre (gestionnaire, ou le système quand le compte du membre est supprimé). */
    record RemoveTopicMemberCommand(@TargetAggregateIdentifier String topicId, Requester requester, String userId)
            implements TopicCommand {}
}
