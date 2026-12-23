package com.joutio.theme.infrastructure.out.persistence.entity;

import com.joutio.microservice.core.domain.model.search.FieldType;
import com.joutio.microservice.core.domain.model.search.Searchable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

/**
 * La carte d'un sujet, lue dans la vue {@code topic_card} (sujet et popularité) : le catalogue se filtre et se trie
 * sur ses colonnes. Tris : {@code followers}, {@code games}, {@code freshAt}, {@code nameFr}.
 */
@Getter
@Entity
@Immutable
@Table(name = "topic_card")
public class TopicCardJpaEntity {

    @Id
    @Searchable(type = FieldType.STRING)
    @Column(name = "topic_id")
    private String topicId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "names", columnDefinition = "jsonb")
    private Map<String, String> names;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "descriptions", columnDefinition = "jsonb")
    private Map<String, String> descriptions;

    @Searchable(type = FieldType.STRING)
    @Column(name = "name_fr")
    private String nameFr;

    /** Les noms normalisés ({@code TextQuery.normalize}), parcourus par la saisie libre d'une recherche. */
    @Searchable(type = FieldType.STRING, text = true)
    @Column(name = "search_text")
    private String searchText;

    @Searchable(type = FieldType.STRING)
    @Column(name = "category")
    private String category;

    @Searchable(type = FieldType.STRING)
    @Column(name = "status")
    private String status;

    @Searchable(type = FieldType.STRING)
    @Column(name = "creator_id")
    private String creatorId;

    @Column(name = "banner_url")
    private String bannerUrl;

    @Column(name = "pictogram_url")
    private String pictogramUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "titles", columnDefinition = "jsonb")
    private Map<String, Map<String, String>> titles;

    @Searchable(type = FieldType.BOOLEAN)
    @Column(name = "official")
    private boolean official;

    @Searchable(type = FieldType.NUMBER)
    @Column(name = "followers")
    private int followers;

    @Searchable(type = FieldType.NUMBER)
    @Column(name = "games")
    private int games;

    @Searchable(type = FieldType.NUMBER)
    @Column(name = "approved_questions")
    private int approvedQuestions;

    @Searchable(type = FieldType.DATE)
    @Column(name = "fresh_at")
    private Instant freshAt;
}
