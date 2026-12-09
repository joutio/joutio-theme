package com.joutio.theme.domain.port.out;

import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.model.QuestionAnswerStats;

import java.util.Optional;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** Les compteurs de réponses de chaque question, base de sa difficulté. */
@SecondaryPort
public interface QuestionAnswerStatsRepositoryPort {

    Optional<QuestionAnswerStats> findById(QuestionIdentifier questionId);

    void save(QuestionAnswerStats stats);
}
