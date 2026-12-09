package com.joutio.theme.domain.model;

/** Le rôle d'un membre dans l'équipe d'un sujet. */
public enum TopicTeamRole {
    /** Le créateur du sujet, premier membre, protégé. */
    CREATOR,
    /** Gère le sujet s'il est Premium, sinon agit en rédacteur. */
    ADMIN,
    /** Rédige ses propres questions. */
    WRITER;

    /** Ce rôle se donne seulement à un membre Premium. */
    public boolean requiresPremium() {
        return this == ADMIN;
    }
}
