package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Côté commande : une question d'une partie, telle que game l'a figée. */
@Getter
@Setter
@Entity
@Table(name = "cmd_game_question")
public class CommandGameQuestionJpaEntity {

    @EmbeddedId
    private CommandGameQuestionKey id;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "snapshot", nullable = false, columnDefinition = "jsonb")
    private QuestionReportSnapshotJson snapshot;
}
