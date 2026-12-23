package com.joutio.theme.application.port.out;

import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.model.QuestionAnswerStats;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.Optional;

/** Les compteurs de réponses de chaque question, base de sa difficulté. */
@SecondaryPort
public interface QuestionAnswerStatsRepositoryPort {

    Optional<QuestionAnswerStats> findById(QuestionIdentifier questionId);

    void save(QuestionAnswerStats stats);
}
