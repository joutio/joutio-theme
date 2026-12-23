package com.joutio.theme.infrastructure.out.persistence.repository;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.core.GenericTypeResolver;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.parser.PartTree;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.stream.Stream;

/**
 * Chaque méthode des repositories est une requête dérivée de son nom : son chemin de propriétés doit exister sur
 * l'entité, ce que Spring Data ne vérifierait qu'au démarrage.
 */
class DerivedQueriesTest {

    static Stream<Method> methods() {
        return Stream.of(
                        TopicJpaRepository.class,
                        TopicCardJpaRepository.class,
                        TopicPopularityJpaRepository.class,
                        TopicModerationJpaRepository.class,
                        TopicPlayedGameJpaRepository.class,
                        TopicFollowerJpaRepository.class,
                        TopicSeedLockJpaRepository.class,
                        QuestionJpaRepository.class,
                        QuestionEditorJpaRepository.class,
                        QuestionReportJpaRepository.class,
                        QuestionReportCountJpaRepository.class,
                        QuestionAnswerRecordJpaRepository.class,
                        QuestionAnswerStatsJpaRepository.class,
                        CommandPlayerRightsJpaRepository.class,
                        CommandCreatorTopicJpaRepository.class,
                        CommandTopicQuestionJpaRepository.class,
                        CommandTopicMemberJpaRepository.class,
                        CommandGameJpaRepository.class,
                        CommandGameSeatJpaRepository.class,
                        CommandGameQuestionJpaRepository.class,
                        PlayerRightsJpaRepository.class)
                .flatMap(repository -> Arrays.stream(repository.getDeclaredMethods()));
    }

    @ParameterizedTest
    @MethodSource("methods")
    void resolvesOnItsEntity(Method method) {
        Class<?> entity = GenericTypeResolver.resolveTypeArguments(method.getDeclaringClass(), Repository.class)[0];

        new PartTree(method.getName(), entity);
    }
}
