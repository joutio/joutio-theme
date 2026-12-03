package com.joutio.theme.domain.port.out;

import com.joutio.theme.domain.model.TopicTeamRole;

import java.util.Map;

/** Port sortant - l'équipe d'un sujet, lue par les commandes pour vérifier les droits. */
public interface TopicTeamRepositoryPort {

    /** Les membres du sujet et leur rôle, créateur compris. */
    Map<String, TopicTeamRole> members(String topicId);
}
