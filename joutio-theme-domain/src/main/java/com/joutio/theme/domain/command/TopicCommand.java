package com.joutio.theme.domain.command;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDescription;
import com.joutio.theme.domain.model.TopicDescriptions;
import com.joutio.theme.domain.model.TopicName;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicTierTitles;
import com.joutio.theme.domain.model.TopicTitles;
import com.joutio.theme.domain.model.TopicUnpublishReason;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.jmolecules.architecture.cqrs.Command;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Commandes d'un sujet, une par champ. Les droits sont vérifiés par {@code TopicAggregate} depuis le {@link Requester}
 * et son rôle dans l'équipe ; les commandes du système passent {@link Requester#system()}. Chaque commande porte son
 * instant.
 */
public sealed interface TopicCommand {

    TopicIdentifier topicId();

    Requester requester();

    /** Crée un brouillon ; {@code official} n'est accepté que d'un administrateur de Joutio. */
    @Command
    record CreateTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            TopicNames names,
            TopicDescriptions descriptions,
            TopicCategory category,
            @Nullable MediaUrl imageUrl,
            @Nullable MediaUrl pictogramUrl,
            TopicTitles titles,
            boolean official,
            Instant createdAt) implements TopicCommand {
    }

    /** Le nom dans une langue. */
    @Command
    record UpdateTopicNameCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            Language language,
            TopicName name,
            Instant updatedAt) implements TopicCommand {
    }

    /** La description dans une langue ; nulle, elle est effacée. */
    @Command
    record UpdateTopicDescriptionCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            Language language,
            @Nullable TopicDescription description,
            Instant updatedAt) implements TopicCommand {
    }

    @Command
    record UpdateTopicCategoryCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            TopicCategory category,
            Instant updatedAt) implements TopicCommand {
    }

    /** La vignette ; nulle, elle est effacée. */
    @Command
    record UpdateTopicImageCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            @Nullable MediaUrl imageUrl,
            Instant updatedAt) implements TopicCommand {
    }

    /** La bannière ; nulle, elle est effacée. */
    @Command
    record UpdateTopicBannerCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            @Nullable MediaUrl bannerUrl,
            Instant updatedAt) implements TopicCommand {
    }

    /** Le pictogramme ; nul, il est effacé. */
    @Command
    record UpdateTopicPictogramCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            @Nullable MediaUrl pictogramUrl,
            Instant updatedAt) implements TopicCommand {
    }

    /** Les titres d'une langue, par palier ; aucun titre les efface. */
    @Command
    record UpdateTopicTitlesCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            Language language,
            TopicTierTitles titles,
            Instant updatedAt) implements TopicCommand {
    }

    /** Le badge « Officiel » (administrateur de Joutio). */
    @Command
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
    @Command
    record PublishTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            Instant publishedAt) implements TopicCommand {
    }

    /**
     * Repasse le sujet publié en brouillon : à la demande d'un gestionnaire, ou du système. Sans effet sur un
     * brouillon. Traitée par {@code TopicCommandHandler}, qui compte les questions jouables restantes.
     */
    @Command
    record UnpublishTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            TopicUnpublishReason reason,
            Instant unpublishedAt) implements TopicCommand {
    }

    /** Ferme le sujet (administrateur de Joutio) : brouillon, publication bloquée jusqu'à la réouverture. */
    @Command
    record CloseTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            ModerationNote reason,
            Instant closedAt) implements TopicCommand {
    }

    /** Rouvre un sujet fermé (administrateur de Joutio) ; il reste brouillon. */
    @Command
    record ReopenTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            Instant reopenedAt) implements TopicCommand {
    }

    /** Supprime un brouillon (créateur). */
    @Command
    record DeleteTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            Instant deletedAt) implements TopicCommand {
    }

    /**
     * Ajoute un membre (gestionnaire Premium) ; {@code memberPremium} : le Premium du membre, requis pour le rôle
     * {@code ADMIN}.
     */
    @Command
    record AddTopicMemberCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            PlayerIdentifier memberId,
            TopicTeamRole role,
            boolean memberPremium,
            Instant addedAt) implements TopicCommand {
    }

    /** Change le rôle d'un membre (gestionnaire) ; le rôle {@code ADMIN} demande le Premium du membre. */
    @Command
    record UpdateTopicMemberRoleCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            PlayerIdentifier memberId,
            TopicTeamRole role,
            boolean memberPremium,
            Instant updatedAt) implements TopicCommand {
    }

    /** Retire un membre (gestionnaire, ou le système quand le compte du membre est supprimé). */
    @Command
    record RemoveTopicMemberCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            Requester requester,
            PlayerIdentifier memberId,
            Instant removedAt) implements TopicCommand {
    }
}
