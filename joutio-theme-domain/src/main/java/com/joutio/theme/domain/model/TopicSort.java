package com.joutio.theme.domain.model;

/**
 * Tris exposés pour la liste du catalogue.
 */
public enum TopicSort {
    /** Les plus suivis d'abord. */
    POPULAR,
    /** Les plus joués d'abord (parties créées sur le thème, tous joueurs confondus). */
    MOST_PLAYED,
    /** Ordre alphabétique. */
    ALPHA,
    /** Les plus récemment publiés / mis à jour d'abord (accueil « nouveaux thèmes »). */
    RECENT,
    /**
     * Les plus joués en ce moment (accueil « En ce moment ») : parties créées sur la fenêtre
     * {@link TopicRules#TRENDING_WINDOW}, puis toutes les parties, puis le nom.
     */
    TRENDING
}
