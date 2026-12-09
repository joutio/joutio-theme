package com.joutio.theme.infrastructure.out.persistence.entity;

import com.joutio.microservice.core.domain.model.search.FieldType;
import com.joutio.microservice.core.domain.model.search.Searchable;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Read model du sujet ({@code Topic}) ; {@code version} est la séquence de son agrégat. */
@Getter
@Setter
@Entity
@Table(name = "topic")
public class TopicJpaEntity {

    @Id
    @Searchable(type = FieldType.STRING)
    @Column(name = "topic_id", nullable = false)
    private String topicId;

    /** Noms par code de langue. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "names", nullable = false, columnDefinition = "jsonb")
    private Map<String, String> names = new LinkedHashMap<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "descriptions", nullable = false, columnDefinition = "jsonb")
    private Map<String, String> descriptions = new LinkedHashMap<>();

    /** Le nom français, toujours présent : tri alphabétique. */
    @Searchable(type = FieldType.STRING)
    @Column(name = "name_fr", nullable = false)
    private String nameFr;

    /** Les noms normalisés ({@code SearchText}) : recherche insensible aux accents et à la casse. */
    @Searchable(type = FieldType.STRING, alias = "name")
    @Column(name = "search_text", nullable = false, length = 1024)
    private String searchText;

    @Searchable(type = FieldType.STRING)
    @Column(name = "category", nullable = false, length = 32)
    private String category;

    @Searchable(type = FieldType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Searchable(type = FieldType.STRING)
    @Column(name = "creator_id", nullable = false)
    private String creatorId;

    @Column(name = "updated_by", nullable = false)
    private String updatedBy;

    @Column(name = "image_url", length = 1024)
    private String imageUrl;

    @Column(name = "banner_url", length = 1024)
    private String bannerUrl;

    @Column(name = "pictogram_url", length = 1024)
    private String pictogramUrl;

    /** Titres par code de langue puis par palier. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "titles", nullable = false, columnDefinition = "jsonb")
    private Map<String, Map<String, String>> titles = new LinkedHashMap<>();

    @Searchable(type = FieldType.DATE)
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Searchable(type = FieldType.DATE)
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Searchable(type = FieldType.BOOLEAN)
    @Column(name = "official", nullable = false)
    private boolean official;

    @Searchable(type = FieldType.BOOLEAN)
    @Column(name = "closed", nullable = false)
    private boolean closed;

    @Column(name = "closed_reason", length = 500)
    private String closedReason;

    @Column(name = "version", nullable = false)
    private long version;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "topic_member", joinColumns = @JoinColumn(name = "topic_id"))
    private List<TopicMemberJpaEmbeddable> members = new ArrayList<>();
}
