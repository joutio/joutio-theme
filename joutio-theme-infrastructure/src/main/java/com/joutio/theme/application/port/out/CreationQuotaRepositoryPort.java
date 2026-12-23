package com.joutio.theme.application.port.out;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.TopicStatus;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * L'écriture de la mini-projection côté commande des plafonds de création : une ligne par fait, enregistrée par son
 * identifiant, pour qu'un rejeu redonne le même état. Réservée à {@code CreationQuotaProjector} ; aucune lecture servie.
 */
@SecondaryPort
public interface CreationQuotaRepositoryPort {

    void saveTopic(TopicIdentifier topicId, PlayerIdentifier creatorId, TopicStatus status);

    /** Sans effet si le sujet n'y est pas. */
    void updateTopicStatus(TopicIdentifier topicId, TopicStatus status);

    void deleteTopic(TopicIdentifier topicId);

    void saveQuestion(QuestionIdentifier questionId, TopicIdentifier topicId, PlayerIdentifier authorId,
                      QuestionStatus status);

    /** Sans effet si la question n'y est pas. */
    void updateQuestionStatus(QuestionIdentifier questionId, QuestionStatus status);

    void deleteQuestion(QuestionIdentifier questionId);

    /**
     * Compte supprimé, effacé sans événement de l'event store : ses sujets et leurs questions, ses questions dans
     * d'autres sujets.
     */
    void forget(PlayerIdentifier playerId);
}
