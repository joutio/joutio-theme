package com.joutio.theme.domain.model;

/** Ce qu'un membre de l'équipe peut faire d'une question, chacune une commande de {@code QuestionAggregate}. */
public enum QuestionAction {
    /** Contenu, bonne réponse, image. */
    EDIT,
    APPROVE,
    REJECT,
    RESUBMIT,
    REINSTATE,
    ARCHIVE,
    RESTORE,
    DELETE
}
