package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.EmbeddedId;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Une réponse humaine comptée, une seule fois par partie, manche et joueur. */
@Getter
@Setter
@Entity
@Table(name = "question_answer_record")
public class QuestionAnswerRecordJpaEntity {

    @EmbeddedId
    private QuestionAnswerRecordKey id;

    @Column(name = "question_id", nullable = false)
    private String questionId;

    @Column(name = "correct", nullable = false)
    private boolean correct;

    @Column(name = "answered_at", nullable = false)
    private Instant answeredAt;
}
