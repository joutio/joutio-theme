package com.joutio.theme.domain.model;

/** Pourquoi un sujet publié repasse en brouillon, communiqué à son créateur (DSA art. 17). */
public enum TopicUnpublishReason {
    /** À la demande d'un gestionnaire du sujet. */
    AUTHOR_REQUEST,
    /** Moins de {@link TopicRules#MIN_QUESTIONS_TO_PUBLISH} questions jouables. */
    NOT_ENOUGH_QUESTIONS,
    /** Les questions d'un compte supprimé sont parties, le sujet n'est plus jouable. */
    ACCOUNT_DELETION
}
