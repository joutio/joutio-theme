package com.joutio.theme.infrastructure.out.persistence.entity;

import com.joutio.microservice.core.domain.model.search.FieldType;
import com.joutio.microservice.core.domain.model.search.Searchable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

/**
 * La question vue par l'atelier et la console, lue dans la vue {@code question_editor} (question et compteurs de
 * signalements) : la console se filtre et se trie sur ses colonnes.
 */
@Getter
@Entity
@Immutable
@Table(name = "question_editor")
public class QuestionEditorJpaEntity extends QuestionColumns {

    @Searchable(type = FieldType.NUMBER)
    @Column(name = "open_reports")
    private int openReports;

    @Searchable(type = FieldType.NUMBER)
    @Column(name = "total_reports")
    private int totalReports;

    @Searchable(type = FieldType.DATE)
    @Column(name = "last_reported_at")
    private Instant lastReportedAt;
}
