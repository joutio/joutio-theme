package com.joutio.theme.domain.model;

/** Ce qu'un lecteur peut faire d'un sujet dans l'atelier, chacune une ou plusieurs commandes de {@code TopicAggregate}. */
public enum TopicAction {
    /** Nom, description, univers, bannière, pictogramme, titres. */
    EDIT,
    PUBLISH,
    UNPUBLISH,
    DELETE,
    ADD_QUESTION,
    /** Changer le rôle d'un membre, le retirer. */
    MANAGE_TEAM,
    ADD_MEMBERS,
    /** Valider, rejeter, traiter les signalements. */
    MODERATE
}
