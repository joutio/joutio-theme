package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Read model de la question ({@code Question}) ; {@code version} est la séquence de son agrégat. */
@Entity
@Table(name = "question")
public class QuestionJpaEntity extends QuestionColumns {
}
