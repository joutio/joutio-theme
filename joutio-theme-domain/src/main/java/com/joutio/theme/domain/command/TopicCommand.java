package com.joutio.theme.domain.command;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicUnpublishReason;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Map;

/**
 * Commandes d'un sujet, une par champ. Les droits sont vérifiés par {@code TopicAggregate} depuis le {@link Requester}
 * et son rôle dans l'équipe ; les commandes du système passent {@link Requester#system()}. Chaque commande porte son
 * instant.
 */
public sealed interface TopicCommand {

    TopicIdentifier topicId();

    Requester requester();

    /** Crée un brouillon ; {@code official} n'est accepté que d'un administrateur de Joutio. */
    record CreateTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            Map<Language, String> names,
            Map<Language, String> descriptions,
            TopicCategory category,
            @Nullable String imageUrl,
            @Nullable String pictogramUrl,
            Map<Language, Map<String, String>> titles,
            boolean official,
            Instant createdAt) implements TopicCommand {
    }

    /** Le nom dans une langue ; le français est obligatoire. */
    record UpdateTopicNameCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            Language language,
            String name,
            Instant updatedAt) implements TopicCommand {
    }

    /** La description dans une langue ; vide, elle est effacée. */
    record UpdateTopicDescriptionCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            Language language,
            @Nullable String description,
            Instant updatedAt) implements TopicCommand {
    }

    record UpdateTopicCategoryCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            TopicCategory category,
            Instant updatedAt) implements TopicCommand {
    }

    /** La vignette ; vide, elle est effacée. */
    record UpdateTopicImageCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            @Nullable String imageUrl,
            Instant updatedAt) implements TopicCommand {
    }

    /** La bannière ; vide, elle est effacée. */
    record UpdateTopicBannerCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            @Nullable String bannerUrl,
            Instant updatedAt) implements TopicCommand {
    }

    /** Le pictogramme ; vide, il est effacé. */
    record UpdateTopicPictogramCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            @Nullable String pictogramUrl,
            Instant updatedAt) implements TopicCommand {
    }

    /** Les titres d'une langue, par palier ; une carte vide les efface. */
    record UpdateTopicTitlesCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            Language language,
            Map<String, String> titles,
            Instant updatedAt) implements TopicCommand {
    }

    /** Le badge « Officiel » (administrateur de Joutio). */
    record UpdateTopicOfficialCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            boolean official,
            Instant updatedAt) implements TopicCommand {
    }

    /**
     * Publie le brouillon (gestionnaire). Traitée par {@code TopicCommandHandler}, qui compte les questions jouables
     * du sujet avant d'appeler l'agrégat.
     */
    record PublishTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            Instant publishedAt) implements TopicCommand {
    }

    /**
     * Repasse le sujet publié en brouillon : à la demande d'un gestionnaire, ou du système. Sans effet sur un
     * brouillon. Traitée par {@code TopicCommandHandler}, qui compte les questions jouables restantes.
     */
    record UnpublishTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            TopicUnpublishReason reason,
            Instant unpublishedAt) implements TopicCommand {
    }

    /** Ferme le sujet (administrateur de Joutio) : brouillon, publication bloquée jusqu'à la réouverture. */
    record CloseTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            String reason,
            Instant closedAt) implements TopicCommand {
    }

    /** Rouvre un sujet fermé (administrateur de Joutio) ; il reste brouillon. */
    record ReopenTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            Instant reopenedAt) implements TopicCommand {
    }

    /** Supprime un brouillon (créateur). */
    record DeleteTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            Instant deletedAt) implements TopicCommand {
    }

    /**
     * Ajoute un membre (gestionnaire Premium) ; {@code memberPremium} : le Premium du membre, requis pour le rôle
     * {@code ADMIN}.
     */
    record AddTopicMemberCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            PlayerIdentifier memberId,
            TopicTeamRole role,
            boolean memberPremium,
            Instant addedAt) implements TopicCommand {
    }

    /** Change le rôle d'un membre (gestionnaire) ; le rôle {@code ADMIN} demande le Premium du membre. */
    record UpdateTopicMemberRoleCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            PlayerIdentifier memberId,
            TopicTeamRole role,
            boolean memberPremium,
            Instant updatedAt) implements TopicCommand {
    }

    /** Retire un membre (gestionnaire, ou le système quand le compte du membre est supprimé). */
    record RemoveTopicMemberCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            PlayerIdentifier memberId,
            Instant removedAt) implements TopicCommand {
    }
}
