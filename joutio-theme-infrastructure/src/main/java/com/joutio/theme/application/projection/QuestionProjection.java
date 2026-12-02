package com.joutio.theme.application.projection;

import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.model.Question;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.function.UnaryOperator;

/**
 * Read model des questions ({@code question_entry}). Passe avant les autres handlers du groupe ({@code @Order(0)}) :
 * les compteurs du sujet et la file se calculent sur l'état écrit ici.
 */
@Component
@Order(0)
@ProcessingGroup("theme-projection")
public class QuestionProjection {

    private final QuestionRepositoryPort questions;

    public QuestionProjection(QuestionRepositoryPort questions) {
        this.questions = questions;
    }

    @EventHandler
    public void on(QuestionEvent.QuestionCreatedEvent event) {
        questions.save(Question.builder()
                .questionId(event.questionId())
                .topicId(event.topicId())
                .contents(new EnumMap<>(event.contents()))
                .imageUrl(event.imageUrl())
                .correctAnswer(event.correctAnswer())
                .status(QuestionStatus.PENDING)
                .creatorId(event.creatorId())
                .updatedBy(event.creatorId())
                .createdAt(event.createdAt())
                .updatedAt(event.createdAt())
                .build());
    }

    @EventHandler
    public void on(QuestionEvent.QuestionEditedEvent event) {
        update(event.questionId(), question -> question.toBuilder()
                .contents(new EnumMap<>(event.contents()))
                .correctAnswer(event.correctAnswer())
                .imageUrl(event.imageUrl())
                .updatedBy(event.updatedBy())
                .updatedAt(event.editedAt())
                .build());
    }

    @EventHandler
    public void on(QuestionEvent.QuestionStatusChangedEvent event) {
        update(event.questionId(), question -> {
            Question.QuestionBuilder builder = question.toBuilder()
                    .status(event.status())
                    .updatedBy(event.requestedBy())
                    .updatedAt(event.changedAt());
            switch (event.status()) {
                case REJECTED -> builder.rejectionReason(event.reason());
                case SUSPENDED -> builder.suspensionReason(event.suspensionReason())
                        .suspensionNote(event.note())
                        .suspendedAt(event.changedAt())
                        .suspendedBy(event.requestedBy());
                case ARCHIVED -> builder.archiveNote(event.note())
                        .archivedAt(event.changedAt())
                        .archivedBy(event.requestedBy());
                case APPROVED -> {
                    if (event.previousStatus() == QuestionStatus.SUSPENDED) {
                        builder.reinstatedAt(event.changedAt());
                    }
                }
                case PENDING -> {
                    builder.rejectionReason(null);
                    if (event.previousStatus() == QuestionStatus.ARCHIVED) {
                        builder.restoredAt(event.changedAt());
                    }
                }
            }
            return builder.build();
        });
    }

    @EventHandler
    public void on(QuestionEvent.QuestionDifficultyUpdatedEvent event) {
        update(event.questionId(), question -> question.toBuilder().difficulty(event.difficulty()).build());
    }

    @EventHandler
    public void on(QuestionEvent.QuestionDeletedEvent event) {
        questions.deleteById(event.questionId());
    }

    private void update(String questionId, UnaryOperator<Question> change) {
        questions.findById(questionId).ifPresent(question -> questions.save(change.apply(question)));
    }
}
