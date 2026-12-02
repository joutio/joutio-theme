package com.joutio.theme.domain.model;

/** Événements de la liste des sujets d'un membre, versionnés par le compteur de sa liste. */
public sealed interface TopicsByMemberEventResponse {

    /** Le joueur entre dans l'équipe d'un sujet (création, ajout), ou y change de rôle. */
    record Joined(String topicId, TopicTeamRole role) implements TopicsByMemberEventResponse {
    }

    /** Le joueur quitte l'équipe d'un sujet, ou le sujet est supprimé. */
    record Left(String topicId) implements TopicsByMemberEventResponse {
    }
}
