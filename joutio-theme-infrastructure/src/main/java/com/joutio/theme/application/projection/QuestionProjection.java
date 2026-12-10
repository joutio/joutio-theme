package com.joutio.theme.application.projection;

import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.query.Question;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


/** Read model de la question ({@code question}), construit depuis ses faits. */
@Component
@Order(0)
@ProcessingGroup("theme-projection")
public class QuestionProjection {

    private final QuestionRepositoryPort questions;

    public QuestionProjection(QuestionRepositoryPort questions) {
        this.questions = questions;
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionCreatedEvent event, @SequenceNumber long sequence) {
        questions.save(Question.created(event, sequence));
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionDeletedEvent event) {
        questions.delete(event.questionId());
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent event, @SequenceNumber long sequence) {
        Question question = questions.findById(event.questionId()).orElseThrow();
        questions.save(question.apply(event, sequence));
    }
}
