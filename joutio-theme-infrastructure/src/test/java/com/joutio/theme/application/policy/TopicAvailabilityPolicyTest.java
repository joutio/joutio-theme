package com.joutio.theme.application.policy;

import com.joutio.theme.application.port.out.PlayableQuestionsPort;
import com.joutio.theme.application.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.application.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.command.QuestionReportCommand;
import com.joutio.theme.domain.command.TopicCommand;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportThreadIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.PlayableQuestions;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.model.QuestionSuspensionReason;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicUnpublishReason;
import com.joutio.theme.domain.query.QuestionReport;
import com.joutio.theme.domain.query.Topic;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TopicAvailabilityPolicyTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");
    private static final QuestionIdentifier QUESTION = new QuestionIdentifier("question-1");
    private static final PlayerIdentifier STAFF = new PlayerIdentifier("staff");

    private final TopicRepositoryPort topics = mock(TopicRepositoryPort.class);
    private final QuestionReportRepositoryPort reports = mock(QuestionReportRepositoryPort.class);
    private final PlayableQuestionsPort playable = mock(PlayableQuestionsPort.class);
    private final CommandGateway commands = mock(CommandGateway.class);
    private final TopicAvailabilityPolicy policy = new TopicAvailabilityPolicy(topics, reports, playable, commands);

    @Test
    void publishedTopic_belowTheThreshold_isUnpublished() {
        when(topics.findById(TOPIC)).thenReturn(Optional.of(topic(TopicStatus.PUBLISHED)));
        when(playable.count(TOPIC)).thenReturn(new PlayableQuestions(6));

        policy.on(suspended());

        ArgumentCaptor<TopicCommand.UnpublishTopicCommand> sent =
                ArgumentCaptor.forClass(TopicCommand.UnpublishTopicCommand.class);
        verify(commands).send(sent.capture());
        assertThat(sent.getValue().reason()).isEqualTo(TopicUnpublishReason.NOT_ENOUGH_QUESTIONS);
    }

    @Test
    void publishedTopic_atTheThreshold_staysPublished() {
        when(topics.findById(TOPIC)).thenReturn(Optional.of(topic(TopicStatus.PUBLISHED)));
        when(playable.count(TOPIC)).thenReturn(new PlayableQuestions(7));

        policy.on(suspended());

        verify(commands, never()).send(any());
    }

    @Test
    void draft_isLeftAlone() {
        when(topics.findById(TOPIC)).thenReturn(Optional.of(topic(TopicStatus.DRAFT)));

        policy.on(suspended());

        verify(commands, never()).send(any());
    }

    @Test
    void deletedQuestion_resolvesItsOpenReports() {
        QuestionReport open = QuestionReport.builder()
                .reportId(new QuestionReportIdentifier("report-1"))
                .threadId(QuestionReportThreadIdentifier.of(QUESTION))
                .questionId(QUESTION)
                .topicId(TOPIC)
                .status(QuestionReportStatus.OPEN)
                .build();
        when(reports.findByQuestionAndStatus(QUESTION, QuestionReportStatus.OPEN)).thenReturn(List.of(open));

        policy.on(new QuestionEvent.QuestionDeletedEvent(QUESTION, TOPIC, STAFF, NOW));

        ArgumentCaptor<QuestionReportCommand.ResolveQuestionReportCommand> sent =
                ArgumentCaptor.forClass(QuestionReportCommand.ResolveQuestionReportCommand.class);
        verify(commands).send(sent.capture());
        assertThat(sent.getValue().reportId()).isEqualTo(open.reportId());
    }

    private static QuestionEvent.QuestionSuspendedEvent suspended() {
        return new QuestionEvent.QuestionSuspendedEvent(QUESTION, TOPIC, QuestionSuspensionReason.AUTO_REPORT_THRESHOLD,
                null, STAFF, NOW);
    }

    private static Topic topic(TopicStatus status) {
        return Topic.builder().topicId(TOPIC).status(status).build();
    }
}
