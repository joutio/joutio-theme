package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Les réponses humaines d'une question : la base de sa difficulté. */
@Getter
@Setter
@Entity
@Table(name = "question_answer_stats")
public class QuestionAnswerStatsJpaEntity {

    @Id
    @Column(name = "question_id", nullable = false)
    private String questionId;

    @Column(name = "answer_count", nullable = false)
    private int answerCount;

    @Column(name = "correct_count", nullable = false)
    private int correctCount;
}
