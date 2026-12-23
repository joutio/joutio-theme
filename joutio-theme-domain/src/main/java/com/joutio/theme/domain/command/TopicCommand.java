package com.joutio.theme.domain.command;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.ModerationNote;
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

/**
 * Commandes d'un sujet, une par champ. Chacune porte l'identifiant du demandeur : {@code TopicAggregate} lit ses droits
 * côté commande ({@link com.joutio.theme.domain.model.RequesterRights}) et son rôle dans l'équipe ; les commandes du
 * système passent le compte système. Aucune ne porte d'instant : le handler date le fait.
 */
public sealed interface TopicCommand {

    TopicIdentifier topicId();

    PlayerIdentifier requesterId();

    /** Crée un brouillon ; {@code official} n'est accepté que d'un administrateur de Joutio. */
    @Command
    record CreateTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId,
            TopicNames names,
            TopicDescriptions descriptions,
            TopicCategory category,
            @Nullable MediaUrl bannerUrl,
            @Nullable MediaUrl pictogramUrl,
            TopicTitles titles,
            boolean official) implements TopicCommand {
    }

    /** Le nom dans une langue. */
    @Command
    record UpdateTopicNameCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId,
            Language language,
            TopicName name) implements TopicCommand {
    }

    /** La description dans une langue ; nulle, elle est effacée. */
    @Command
    record UpdateTopicDescriptionCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId,
            Language language,
            @Nullable TopicDescription description) implements TopicCommand {
    }

    @Command
    record UpdateTopicCategoryCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId,
            TopicCategory category) implements TopicCommand {
    }

    /** La bannière, l'image du sujet (grandes cartes, écran du sujet, vignettes) ; nulle, elle est effacée. */
    @Command
    record UpdateTopicBannerCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId,
            @Nullable MediaUrl bannerUrl) implements TopicCommand {
    }

    /** Le pictogramme ; nul, il est effacé. */
    @Command
    record UpdateTopicPictogramCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId,
            @Nullable MediaUrl pictogramUrl) implements TopicCommand {
    }

    /** Les titres d'une langue, par palier ; aucun titre les efface. */
    @Command
    record UpdateTopicTitlesCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId,
            Language language,
            TopicTierTitles titles) implements TopicCommand {
    }

    /** Le badge « Officiel » (administrateur de Joutio). */
    @Command
    record UpdateTopicOfficialCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId,
            boolean official) implements TopicCommand {
    }

    /**
     * Publie le brouillon (gestionnaire), s'il a assez de questions jouables ({@code PlayableQuestionsPort}).
     */
    @Command
    record PublishTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId) implements TopicCommand {
    }

    /**
     * Repasse le sujet publié en brouillon : à la demande d'un gestionnaire, ou du système. Sans effet sur un
     * brouillon. Le fait porte les questions jouables restantes ({@code PlayableQuestionsPort}).
     */
    @Command
    record UnpublishTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId,
            TopicUnpublishReason reason) implements TopicCommand {
    }

    /** Ferme le sujet (administrateur de Joutio) : brouillon, publication bloquée jusqu'à la réouverture. */
    @Command
    record CloseTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId,
            ModerationNote reason) implements TopicCommand {
    }

    /** Rouvre un sujet fermé (administrateur de Joutio) ; il reste brouillon. */
    @Command
    record ReopenTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId) implements TopicCommand {
    }

    /** Supprime un brouillon (créateur). */
    @Command
    record DeleteTopicCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId) implements TopicCommand {
    }

    /** Ajoute un membre (gestionnaire Premium) ; le rôle {@code ADMIN} demande un membre Premium, lu côté commande. */
    @Command
    record AddTopicMemberCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId,
            PlayerIdentifier memberId,
            TopicTeamRole role) implements TopicCommand {
    }

    /** Change le rôle d'un membre (gestionnaire) ; le rôle {@code ADMIN} demande un membre Premium, lu côté commande. */
    @Command
    record UpdateTopicMemberRoleCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId,
            PlayerIdentifier memberId,
            TopicTeamRole role) implements TopicCommand {
    }

    /** Retire un membre (gestionnaire, ou le système quand le compte du membre est supprimé). */
    @Command
    record RemoveTopicMemberCommand(
            @TargetAggregateIdentifier TopicIdentifier topicId,
            PlayerIdentifier requesterId,
            PlayerIdentifier memberId) implements TopicCommand {
    }
}
