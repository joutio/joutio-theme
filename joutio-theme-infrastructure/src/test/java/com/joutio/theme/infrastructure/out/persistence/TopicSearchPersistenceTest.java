package com.joutio.theme.infrastructure.out.persistence;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.microservice.core.domain.model.search.FilterOperator;
import com.joutio.microservice.core.infrastructure.in.api.request.FilterRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.PageRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDescriptions;
import com.joutio.theme.domain.model.TopicName;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeam;
import com.joutio.theme.domain.model.TopicTitles;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.domain.query.TopicCard;
import com.joutio.theme.infrastructure.out.persistence.adapter.TopicCardRepositoryAdapter;
import com.joutio.theme.infrastructure.out.persistence.adapter.TopicRepositoryAdapter;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicCardJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicCardJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La recherche du catalogue sur le vrai schéma : migrations (index trigramme compris) validées par Hibernate, saisie
 * libre en mots, sans accents ni casse, dans les noms de toutes les langues.
 */
@Testcontainers
@DataJpaTest(properties = {
        "spring.flyway.locations=classpath:db/migration/theme,classpath:db/migration/axon",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes = TopicSearchPersistenceTest.Persistence.class)
class TopicSearchPersistenceTest {

    @Configuration
    @EntityScan(basePackageClasses = TopicCardJpaEntity.class)
    @EnableJpaRepositories(basePackageClasses = TopicCardJpaRepository.class)
    @Import({TopicRepositoryAdapter.class, TopicCardRepositoryAdapter.class})
    static class Persistence {
    }

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    private static final Instant AT = Instant.parse("2026-12-22T10:00:00Z");
    private static final PlayerIdentifier CREATOR = new PlayerIdentifier("ada");

    @Autowired
    private TopicRepositoryAdapter topics;
    @Autowired
    private TopicCardRepositoryAdapter cards;
    @Autowired
    private TestEntityManager entities;

    @BeforeEach
    void catalog() {
        topics.save(topic("rome", TopicStatus.PUBLISHED, "Antiquité romaine", "Roman antiquity"));
        topics.save(topic("greece", TopicStatus.PUBLISHED, "Grèce antique", "Ancient Greece"));
        topics.save(topic("draft", TopicStatus.DRAFT, "Rome impériale", "Imperial Rome"));
        entities.flush();
    }

    @Test
    void every_word_of_the_query_is_a_substring_found_in_any_order_without_accents_or_case() {
        assertThat(found("ROMAINE antiq")).containsExactly("rome");
        assertThat(found("antiq")).containsExactlyInAnyOrder("rome", "greece");
        assertThat(found("rome antique")).isEmpty();
    }

    @Test
    void the_query_reads_the_names_of_every_language() {
        assertThat(found("ancient greece")).containsExactly("greece");
    }

    @Test
    void the_query_combines_with_the_filters() {
        SearchRequest published = SearchRequest.of(
                List.of(new FilterRequest("status", FilterOperator.EQUALS, "PUBLISHED", null, null)),
                List.of(),
                new PageRequest(0, 10)).withQuery("rom");

        assertThat(cards.search(published).content()).extracting(card -> card.topicId().value())
                .containsExactly("rome");
    }

    @Test
    void a_members_topics_are_paged_from_the_most_recently_updated() {
        PlayerIdentifier other = new PlayerIdentifier("grace");
        topics.save(topic("theirs", TopicStatus.DRAFT, "Autre sujet", "Other topic").toBuilder()
                .creatorId(other)
                .team(TopicTeam.createdBy(other))
                .build());
        topics.save(topic("latest", TopicStatus.DRAFT, "Dernier sujet", "Latest topic").toBuilder()
                .updatedAt(AT.plusSeconds(60))
                .build());
        entities.flush();

        SearchResponse<Topic> page = topics.searchByMember(CREATOR,
                SearchRequest.of(List.of(), List.of(), new PageRequest(0, 2)));

        assertThat(page.totalElements()).isEqualTo(4);
        assertThat(page.content()).hasSize(2);
        assertThat(page.content().getFirst().topicId().value()).isEqualTo("latest");
        assertThat(topics.countByCreatorAndStatus(CREATOR, TopicStatus.PUBLISHED)).isEqualTo(2);
    }

    private List<String> found(String query) {
        SearchRequest request = SearchRequest.of(List.of(), List.of(), new PageRequest(0, 10)).withQuery(query);
        return cards.search(request).content().stream().map(TopicCard::topicId).map(TopicIdentifier::value)
                .filter(id -> !id.equals("draft"))
                .toList();
    }

    private static Topic topic(String topicId, TopicStatus status, String french, String english) {
        return Topic.builder()
                .topicId(new TopicIdentifier(topicId))
                .names(new TopicNames(Map.of(Language.FR, new TopicName(french), Language.EN, new TopicName(english))))
                .descriptions(TopicDescriptions.NONE)
                .category(TopicCategory.HISTORY)
                .status(status)
                .creatorId(CREATOR)
                .updatedBy(CREATOR)
                .titles(TopicTitles.NONE)
                .createdAt(AT)
                .updatedAt(AT)
                .team(TopicTeam.createdBy(CREATOR))
                .build();
    }
}
