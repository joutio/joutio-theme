package com.joutio.theme.domain.exception;

import com.joutio.microservice.core.domain.exception.ProblemCategory;

import java.util.Map;

/**
 * Exceptions spécifiques au domaine des thèmes, encapsulant les problèmes liés à la gestion des
 * thèmes.
 */
public final class TopicProblems {

    private TopicProblems() {
        // Classe utilitaire
    }

    public static class TopicNotFoundProblem extends TopicProblem {
        public TopicNotFoundProblem(String topicId) {
            super(
                    topicId,
                    "urn:joutio:topic:notFound",
                    ProblemCategory.BUSINESS_RESOURCE_MISSING,
                    "Topic not found",
                    "The topic " + topicId + " was not found",
                    null);
        }
    }

    public static class TopicCategoryEmptyProblem extends TopicProblem {
        public TopicCategoryEmptyProblem(String topicId) {
            super(topicId, "urn:joutio:topic:categoryEmpty", "Topic category cannot be empty");
        }
    }

    public static class TopicNameEmptyProblem extends TopicProblem {
        public TopicNameEmptyProblem(String topicId) {
            super(topicId, "urn:joutio:topic:nameEmpty", "Topic name cannot be empty");
        }
    }

    public static class CreatorIdEmptyProblem extends TopicProblem {
        public CreatorIdEmptyProblem(String topicId) {
            super(topicId, "urn:joutio:topic:creatorIdEmpty", "Creator ID cannot be empty");
        }
    }

    public static class TopicNotInDraftProblem extends TopicProblem {
        public TopicNotInDraftProblem(String topicId) {
            super(
                    topicId,
                    "urn:joutio:topic:notInDraft",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Topic not in draft status",
                    "The topic " + topicId + " must be in DRAFT status to be published",
                    null);
        }
    }

    public static class TopicNotOwnerProblem extends TopicProblem {
        public TopicNotOwnerProblem(String topicId, String requestedBy) {
            super(
                    topicId,
                    "urn:joutio:topic:notOwner",
                    ProblemCategory.PERMISSION,
                    "Topic action not allowed",
                    "The requester's role in the topic team does not allow this action",
                    Map.of("requestedBy", requestedBy));
        }
    }

    public static class TopicNameTooLongProblem extends TopicProblem {
        public TopicNameTooLongProblem(String topicId, int maxLength) {
            super(
                    topicId,
                    "urn:joutio:topic:nameTooLong",
                    ProblemCategory.VALIDATION,
                    "Topic name too long",
                    "The topic name must not exceed " + maxLength + " characters",
                    null);
        }
    }

    public static class TopicDescriptionTooLongProblem extends TopicProblem {
        public TopicDescriptionTooLongProblem(String topicId, int maxLength) {
            super(
                    topicId,
                    "urn:joutio:topic:descriptionTooLong",
                    ProblemCategory.VALIDATION,
                    "Topic description too long",
                    "The topic description must not exceed " + maxLength + " characters",
                    null);
        }
    }

    public static class TopicImageUrlTooLongProblem extends TopicProblem {
        public TopicImageUrlTooLongProblem(String topicId, int maxLength) {
            super(
                    topicId,
                    "urn:joutio:topic:imageUrlTooLong",
                    ProblemCategory.VALIDATION,
                    "Topic image URL too long",
                    "The topic image URL must not exceed " + maxLength + " characters",
                    null);
        }
    }

    /** Bannière de la fiche sujet (visuel panoramique distinct de la couverture). */
    public static class TopicBannerUrlTooLongProblem extends TopicProblem {
        public TopicBannerUrlTooLongProblem(String topicId, int maxLength) {
            super(
                    topicId,
                    "urn:joutio:topic:bannerUrlTooLong",
                    ProblemCategory.VALIDATION,
                    "Topic banner URL too long",
                    "The topic banner URL must not exceed " + maxLength + " characters",
                    null);
        }
    }

    /** Pictogramme carré de la tuile du catalogue. */
    public static class TopicPictogramUrlTooLongProblem extends TopicProblem {
        public TopicPictogramUrlTooLongProblem(String topicId, int maxLength) {
            super(
                    topicId,
                    "urn:joutio:topic:pictogramUrlTooLong",
                    ProblemCategory.VALIDATION,
                    "Topic pictogram URL too long",
                    "The topic pictogram URL must not exceed " + maxLength + " characters",
                    null);
        }
    }

    /** Titres personnalisés invalides (palier inconnu, libellé vide ou trop long). */
    public static class InvalidTopicTitlesProblem extends TopicProblem {
        public InvalidTopicTitlesProblem(String topicId, String detail) {
            super(
                    topicId,
                    "urn:joutio:topic:invalidTitles",
                    ProblemCategory.VALIDATION,
                    "Invalid topic titles",
                    detail,
                    null);
        }
    }

    public static class TopicUnavailableProblem extends TopicProblem {
        public TopicUnavailableProblem(String topicId) {
            super(
                    topicId,
                    "urn:joutio:topic:unavailable",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Topic unavailable",
                    "This topic is a draft and cannot be played",
                    null);
        }
    }

    /** Publication refusée : sujet fermé par la modération (notification de contenu illicite). */
    public static class TopicClosedProblem extends TopicProblem {
        public TopicClosedProblem(String topicId) {
            super(
                    topicId,
                    "urn:joutio:topic:closed",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Topic closed",
                    "This topic was closed by moderation and cannot be published",
                    null);
        }
    }

    /** Action de l'équipe réservée au Premium (ajouter un membre, nommer un administrateur). */
    public static class TopicMemberNotFoundProblem extends TopicProblem {
        public TopicMemberNotFoundProblem(String topicId, String memberId) {
            super(
                    topicId,
                    "urn:joutio:topic:memberNotFound",
                    ProblemCategory.BUSINESS_RESOURCE_MISSING,
                    "Topic member not found",
                    "The player " + memberId + " is not a member of the topic " + topicId,
                    null);
        }
    }

    public static class TopicPremiumRequiredProblem extends TopicProblem {
        public TopicPremiumRequiredProblem(String topicId) {
            super(
                    topicId,
                    "urn:joutio:authorization:premiumRequired",
                    ProblemCategory.PERMISSION,
                    "Premium required",
                    "Cette fonctionnalité est réservée aux comptes Premium",
                    null);
        }
    }
}
