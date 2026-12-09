package com.joutio.theme.application.projection;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.query.Question;
import com.joutio.theme.domain.query.QuestionQuery.GetQuestionQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Read model de la question ({@code question}), construit depuis ses faits puis émis à {@link GetQuestionQuery}. */
@Component
@Order(0)
@ProcessingGroup("theme-projection")
public class QuestionProjection {

    private final QuestionRepositoryPort questions;
    private final QueryUpdateEmitter emitter;

    public QuestionProjection(QuestionRepositoryPort questions, QueryUpdateEmitter emitter) {
        this.questions = questions;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionCreatedEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        questions.save(Question.created(event, sequence));
        emit(event, sequence, at);
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent.QuestionDeletedEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        questions.delete(event.questionId());
        emit(event, sequence, at);
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        Question question = questions.findById(event.questionId()).orElseThrow();
        questions.save(question.apply(event, sequence));
        emit(event, sequence, at);
    }

    private void emit(QuestionEvent event, long sequence, Instant at) {
        EventEnvelope envelope = EventEnvelope.of(event.questionId().value(), sequence, at, event);
        emitter.emit(GetQuestionQuery.class, query -> query.questionId().equals(event.questionId()), envelope);
    }
}
