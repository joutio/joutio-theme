package com.joutio.theme.infrastructure.out.persistence.entity;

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
    @Column(name = "name_fr", nullable = false)
    private String nameFr;

    /**
     * Les noms normalisés ({@code TextQuery.normalize}), lus par la vue {@code topic_card} : recherche insensible aux accents et à
     * la casse.
     */
    @Column(name = "search_text", nullable = false, length = 1024)
    private String searchText;

    @Column(name = "category", nullable = false, length = 32)
    private String category;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "creator_id", nullable = false)
    private String creatorId;

    @Column(name = "updated_by", nullable = false)
    private String updatedBy;

    @Column(name = "banner_url", length = 1024)
    private String bannerUrl;

    @Column(name = "pictogram_url", length = 1024)
    private String pictogramUrl;

    /** Titres par code de langue puis par palier. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "titles", nullable = false, columnDefinition = "jsonb")
    private Map<String, Map<String, String>> titles = new LinkedHashMap<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "official", nullable = false)
    private boolean official;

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
