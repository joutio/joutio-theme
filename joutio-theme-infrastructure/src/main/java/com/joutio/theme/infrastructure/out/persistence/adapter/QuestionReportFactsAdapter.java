package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.application.port.out.QuestionReportFactsPort;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.domain.model.ReportedGame;
import com.joutio.theme.domain.model.ReportedQuestion;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandGameQuestionKey;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandCreatorTopicJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandGameJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandGameQuestionJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandGameSeatJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandTopicQuestionJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

/** La lecture des tables {@code cmd_*} d'un signalement de question : la question, son sujet, la partie. */
@Component
@SecondaryAdapter
public class QuestionReportFactsAdapter implements QuestionReportFactsPort {

    private final CommandTopicQuestionJpaRepository questions;
    private final CommandCreatorTopicJpaRepository topics;
    private final CommandGameJpaRepository games;
    private final CommandGameSeatJpaRepository seats;
    private final CommandGameQuestionJpaRepository playedQuestions;

    public QuestionReportFactsAdapter(CommandTopicQuestionJpaRepository questions,
                                      CommandCreatorTopicJpaRepository topics,
                                      CommandGameJpaRepository games,
                                      CommandGameSeatJpaRepository seats,
                                      CommandGameQuestionJpaRepository playedQuestions) {
        this.questions = questions;
        this.topics = topics;
        this.games = games;
        this.seats = seats;
        this.playedQuestions = playedQuestions;
    }

    @Override
    @Transactional(readOnly = true)
    public @Nullable ReportedQuestion questionOf(QuestionIdentifier questionId) {
        return questions.findById(questionId.value())
                .flatMap(question -> topics.findById(question.getTopicId()))
                .map(topic -> new ReportedQuestion(
                        questionId,
                        new TopicIdentifier(topic.getTopicId()),
                        new PlayerIdentifier(topic.getCreatorId())))
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public @Nullable ReportedGame gameOf(GameIdentifier gameId, QuestionIdentifier questionId) {
        return games.findById(gameId.value())
                .map(game -> {
                    Set<PlayerIdentifier> players = seats.findByIdGameId(gameId.value()).stream()
                            .map(seat -> new PlayerIdentifier(seat.getId().playerId()))
                            .collect(Collectors.toSet());
                    QuestionReportSnapshot played = playedQuestions
                            .findById(new CommandGameQuestionKey(gameId.value(), questionId.value()))
                            .map(question -> QuestionContentMapping.toSnapshot(question.getSnapshot()))
                            .orElse(null);
                    return new ReportedGame(gameId, game.isFinished(), players, played);
                })
                .orElse(null);
    }
}
