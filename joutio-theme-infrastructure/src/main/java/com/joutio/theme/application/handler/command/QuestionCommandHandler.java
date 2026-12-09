package com.joutio.theme.application.handler.command;

import com.joutio.theme.domain.aggregate.QuestionAggregate;
import com.joutio.theme.domain.aggregate.QuestionReportThreadAggregate;
import com.joutio.theme.domain.command.QuestionCommand;
import com.joutio.theme.domain.command.QuestionReportCommand;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.Topic;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.modelling.command.Aggregate;
import org.axonframework.modelling.command.Repository;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Les commandes de l'atelier sur les questions et leurs signalements : les droits dépendent du rôle du demandeur dans
 * l'équipe du sujet, lu ici dans le read model du sujet puis donné à l'agrégat.
 */
@Component
public class QuestionCommandHandler {

    private final Repository<QuestionAggregate> questions;
    private final Repository<QuestionReportThreadAggregate> threads;
    private final TopicRepositoryPort topics;

    public QuestionCommandHandler(Repository<QuestionAggregate> questions,
                                  Repository<QuestionReportThreadAggregate> threads,
                                  TopicRepositoryPort topics) {
        this.questions = questions;
        this.threads = threads;
        this.topics = topics;
    }

    @CommandHandler
    public void handle(QuestionCommand.CreateQuestionCommand command) throws Exception {
        TopicTeamRole role = roleOf(command.requester(), command.topicId());
        questions.newInstance(() -> new QuestionAggregate(command, role));
    }

    @CommandHandler
    public void handle(QuestionCommand.UpdateQuestionContentCommand command) {
        Aggregate<QuestionAggregate> question = questions.load(command.questionId().value());
        TopicTeamRole role = roleOf(command.requester(), question.invoke(QuestionAggregate::topicId));
        question.execute(aggregate -> aggregate.updateContent(command, role));
    }

    @CommandHandler
    public void handle(QuestionCommand.UpdateQuestionCorrectAnswerCommand command) {
        Aggregate<QuestionAggregate> question = questions.load(command.questionId().value());
        TopicTeamRole role = roleOf(command.requester(), question.invoke(QuestionAggregate::topicId));
        question.execute(aggregate -> aggregate.updateCorrectAnswer(command, role));
    }

    @CommandHandler
    public void handle(QuestionCommand.UpdateQuestionImageCommand command) {
        Aggregate<QuestionAggregate> question = questions.load(command.questionId().value());
        TopicTeamRole role = roleOf(command.requester(), question.invoke(QuestionAggregate::topicId));
        question.execute(aggregate -> aggregate.updateImage(command, role));
    }

    @CommandHandler
    public void handle(QuestionCommand.ApproveQuestionCommand command) {
        Aggregate<QuestionAggregate> question = questions.load(command.questionId().value());
        TopicTeamRole role = roleOf(command.requester(), question.invoke(QuestionAggregate::topicId));
        question.execute(aggregate -> aggregate.approve(command, role));
    }

    @CommandHandler
    public void handle(QuestionCommand.RejectQuestionCommand command) {
        Aggregate<QuestionAggregate> question = questions.load(command.questionId().value());
        TopicTeamRole role = roleOf(command.requester(), question.invoke(QuestionAggregate::topicId));
        question.execute(aggregate -> aggregate.reject(command, role));
    }

    @CommandHandler
    public void handle(QuestionCommand.ResubmitQuestionCommand command) {
        Aggregate<QuestionAggregate> question = questions.load(command.questionId().value());
        TopicTeamRole role = roleOf(command.requester(), question.invoke(QuestionAggregate::topicId));
        question.execute(aggregate -> aggregate.resubmit(command, role));
    }

    @CommandHandler
    public void handle(QuestionCommand.ReinstateQuestionCommand command) {
        Aggregate<QuestionAggregate> question = questions.load(command.questionId().value());
        TopicTeamRole role = roleOf(command.requester(), question.invoke(QuestionAggregate::topicId));
        question.execute(aggregate -> aggregate.reinstate(command, role));
    }

    @CommandHandler
    public void handle(QuestionCommand.ArchiveQuestionCommand command) {
        Aggregate<QuestionAggregate> question = questions.load(command.questionId().value());
        TopicTeamRole role = roleOf(command.requester(), question.invoke(QuestionAggregate::topicId));
        question.execute(aggregate -> aggregate.archive(command, role));
    }

    @CommandHandler
    public void handle(QuestionCommand.RestoreQuestionCommand command) {
        Aggregate<QuestionAggregate> question = questions.load(command.questionId().value());
        TopicTeamRole role = roleOf(command.requester(), question.invoke(QuestionAggregate::topicId));
        question.execute(aggregate -> aggregate.restore(command, role));
    }

    @CommandHandler
    public void handle(QuestionCommand.DeleteQuestionCommand command) {
        Aggregate<QuestionAggregate> question = questions.load(command.questionId().value());
        TopicTeamRole role = roleOf(command.requester(), question.invoke(QuestionAggregate::topicId));
        question.execute(aggregate -> aggregate.delete(command, role));
    }

    @CommandHandler
    public void handle(QuestionReportCommand.ResolveQuestionReportCommand command) {
        Aggregate<QuestionReportThreadAggregate> thread = threads.load(command.threadId().value());
        TopicTeamRole role = roleOf(command.requester(), thread.invoke(QuestionReportThreadAggregate::topicId));
        thread.execute(aggregate -> aggregate.resolve(command, role));
    }

    @CommandHandler
    public void handle(QuestionReportCommand.DismissQuestionReportCommand command) {
        Aggregate<QuestionReportThreadAggregate> thread = threads.load(command.threadId().value());
        TopicTeamRole role = roleOf(command.requester(), thread.invoke(QuestionReportThreadAggregate::topicId));
        thread.execute(aggregate -> aggregate.dismiss(command, role));
    }

    /** Le rôle du demandeur dans l'équipe ; aucun s'il n'en fait pas partie ou si le sujet n'existe plus. */
    private @Nullable TopicTeamRole roleOf(Requester requester, TopicIdentifier topicId) {
        Optional<Topic> topic = topics.findById(topicId);
        if (topic.isEmpty()) {
            return null;
        }
        PlayerIdentifier playerId = requester.playerId();
        return topic.get().roleOf(playerId);
    }
}
