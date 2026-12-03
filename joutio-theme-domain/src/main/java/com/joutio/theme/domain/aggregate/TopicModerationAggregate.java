package com.joutio.theme.domain.aggregate;

import com.joutio.theme.domain.command.TopicModerationCommand;
import com.joutio.theme.domain.event.TopicModerationEvent;
import com.joutio.theme.domain.model.QuestionStatus;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateCreationPolicy;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.modelling.command.CreationPolicy;
import org.axonframework.spring.stereotype.Aggregate;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Ce qui attend l'équipe d'un sujet, identifié par {@code moderation:topicId} : questions à valider, signalées,
 * suspendues. Il garde l'état de chaque question concernée, si bien qu'une commande rejouée ne change rien.
 */
@Aggregate
public class TopicModerationAggregate {

    @AggregateIdentifier
    private String moderationId;
    private final Map<String, QuestionState> questions = new HashMap<>();

    protected TopicModerationAggregate() {
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public void handle(TopicModerationCommand.RecordQuestionStatusCommand command) {
        QuestionState current = questions.getOrDefault(command.questionId(), QuestionState.NONE);
        change(command.topicId(), command.questionId(), new QuestionState(
                command.status() == QuestionStatus.PENDING,
                current.reported(),
                command.status() == QuestionStatus.SUSPENDED), command.at());
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public void handle(TopicModerationCommand.RecordQuestionReportsCommand command) {
        QuestionState current = questions.getOrDefault(command.questionId(), QuestionState.NONE);
        change(command.topicId(), command.questionId(),
                new QuestionState(current.pending(), command.reported(), current.suspended()), command.at());
    }

    @EventSourcingHandler
    void on(TopicModerationEvent.TopicModerationChangedEvent event) {
        this.moderationId = TopicModerationCommand.moderationId(event.topicId());
        QuestionState state = new QuestionState(event.pending(), event.reported(), event.suspended());
        if (state.equals(QuestionState.NONE)) {
            questions.remove(event.questionId());
        } else {
            questions.put(event.questionId(), state);
        }
    }

    private void change(String topicId, String questionId, QuestionState next, Instant at) {
        QuestionState current = questions.getOrDefault(questionId, QuestionState.NONE);
        if (next.equals(current)) {
            return;
        }
        Map<String, QuestionState> after = new HashMap<>(questions);
        after.put(questionId, next);
        AggregateLifecycle.apply(new TopicModerationEvent.TopicModerationChangedEvent(topicId, questionId,
                next.pending(), next.reported(), next.suspended(),
                (int) after.values().stream().filter(QuestionState::pending).count(),
                (int) after.values().stream().filter(QuestionState::reported).count(),
                (int) after.values().stream().filter(QuestionState::suspended).count(),
                at));
    }

    private record QuestionState(boolean pending, boolean reported, boolean suspended) {
        static final QuestionState NONE = new QuestionState(false, false, false);
    }
}
