package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Côté commande : une question, son sujet, son auteur et son statut. */
@Getter
@Setter
@Entity
@Table(name = "cmd_topic_question")
public class CommandTopicQuestionJpaEntity {

    @Id
    @Column(name = "question_id", nullable = false)
    private String questionId;

    @Column(name = "topic_id", nullable = false)
    private String topicId;

    @Column(name = "author_id", nullable = false)
    private String authorId;

    @Column(name = "status", nullable = false)
    private String status;
}
