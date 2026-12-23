package com.joutio.theme.domain.exception;

import com.joutio.microservice.core.domain.exception.BaseProblem;
import com.joutio.microservice.core.domain.exception.ProblemCategory;

import java.util.Map;

/** Les problèmes d'un sujet : ceux de son état portent son identifiant, ceux d'une valeur invalide non. */
public final class TopicProblems {

    private TopicProblems() {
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

    public static class TopicNotInDraftProblem extends TopicProblem {
        public TopicNotInDraftProblem(String topicId) {
            super(
                    topicId,
                    "urn:joutio:topic:notInDraft",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Topic not in draft status",
                    "The topic " + topicId + " must be in DRAFT status",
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

    /** Action de l'équipe réservée au Premium (ajouter un membre, nommer un administrateur). */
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

    public static class TopicNameEmptyProblem extends BaseProblem {
        public TopicNameEmptyProblem() {
            super(
                    "urn:joutio:topic:nameEmpty",
                    ProblemCategory.VALIDATION,
                    "Topic name cannot be empty",
                    "A topic needs a name, in French at least",
                    Map.of());
        }
    }

    public static class TopicNameTooLongProblem extends BaseProblem {
        public TopicNameTooLongProblem(int maxLength) {
            super(
                    "urn:joutio:topic:nameTooLong",
                    ProblemCategory.VALIDATION,
                    "Topic name too long",
                    "The topic name must not exceed " + maxLength + " characters",
                    Map.of());
        }
    }

    public static class TopicDescriptionEmptyProblem extends BaseProblem {
        public TopicDescriptionEmptyProblem() {
            super(
                    "urn:joutio:topic:descriptionEmpty",
                    ProblemCategory.VALIDATION,
                    "Topic description cannot be empty",
                    "An empty description is removed, not kept",
                    Map.of());
        }
    }

    public static class TopicDescriptionTooLongProblem extends BaseProblem {
        public TopicDescriptionTooLongProblem(int maxLength) {
            super(
                    "urn:joutio:topic:descriptionTooLong",
                    ProblemCategory.VALIDATION,
                    "Topic description too long",
                    "The topic description must not exceed " + maxLength + " characters",
                    Map.of());
        }
    }

    /** Titre personnalisé invalide : libellé vide ou trop long. */
    public static class InvalidTopicTitlesProblem extends BaseProblem {
        public InvalidTopicTitlesProblem(String detail) {
            super(
                    "urn:joutio:topic:invalidTitles",
                    ProblemCategory.VALIDATION,
                    "Invalid topic titles",
                    detail,
                    Map.of());
        }
    }

    /**
     * Publication refusée : le créateur a atteint le plafond de sujets publiés de son plan ({@code limit}) ; {@code
     * premiumLimit} : celui de Premium.
     */
    public static class TopicQuotaExceededProblem extends TopicProblem {
        public TopicQuotaExceededProblem(String topicId, int limit, int premiumLimit) {
            super(
                    topicId,
                    "urn:joutio:topic:quotaExceeded",
                    ProblemCategory.BUSINESS_QUOTA_EXCEEDED,
                    "Topic quota exceeded",
                    "The creator has reached the maximum number of published topics",
                    Map.of("limit", limit, "premiumLimit", premiumLimit));
        }
    }

    /**
     * Sujet gelé : son créateur n'est plus Premium et dépasse le plafond gratuit de sujets publiés. Dépublier des
     * sujets ou repasser Premium lève le gel. {@code limit} : le plafond gratuit, {@code premiumLimit} : celui de
     * Premium.
     */
    public static class TopicOverQuotaProblem extends TopicProblem {
        public TopicOverQuotaProblem(String topicId, int limit, int premiumLimit, long published) {
            super(
                    topicId,
                    "urn:joutio:topic:overQuota",
                    ProblemCategory.BUSINESS_INVALID_COMMAND,
                    "Topic locked",
                    "The creator exceeds the free published topics limit: unpublish topics or renew Premium to edit",
                    Map.of("limit", limit, "premiumLimit", premiumLimit, "published", published));
        }
    }
}
