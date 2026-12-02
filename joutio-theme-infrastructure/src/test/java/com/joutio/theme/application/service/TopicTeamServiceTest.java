package com.joutio.theme.application.service;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.theme.domain.model.Topic;
import com.joutio.theme.domain.model.TopicMemberResponse;
import com.joutio.theme.domain.model.TopicMembershipResponse;
import com.joutio.theme.domain.model.TopicTeamResponse;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicsByMemberEventResponse;
import com.joutio.theme.domain.port.out.ListVersionPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import com.joutio.theme.domain.query.TopicQuery;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TopicTeamServiceTest {

    private static final Instant AT = Instant.parse("2026-12-01T10:00:00Z");

    private final TopicTeamRepositoryPort teams = mock(TopicTeamRepositoryPort.class);
    private final TopicRepositoryPort topics = mock(TopicRepositoryPort.class);
    private final ListVersionPort versions = mock(ListVersionPort.class);
    private final QueryUpdateEmitter emitter = mock(QueryUpdateEmitter.class);
    private final TopicTeamService service = new TopicTeamService(teams, topics, versions, emitter);

    @Test
    void team_carriesMembersAndTopicVersion() {
        when(topics.findById("t1")).thenReturn(Optional.of(Topic.builder().topicId("t1").version(12).build()));
        Map<String, TopicTeamRole> members = new LinkedHashMap<>();
        members.put("creator", TopicTeamRole.CREATOR);
        members.put("writer", TopicTeamRole.WRITER);
        when(teams.members("t1")).thenReturn(members);

        var team = service.team("t1");

        assertThat(team.members()).containsExactly(
                new TopicMemberResponse("creator", TopicTeamRole.CREATOR),
                new TopicMemberResponse("writer", TopicTeamRole.WRITER));
        assertThat(team.version()).isEqualTo(12);
    }

    @Test
    void team_isNullWithoutTopic() {
        when(topics.findById("missing")).thenReturn(Optional.empty());

        assertThat(service.team("missing")).isNull();
    }

    @Test
    void topicsByMember_carriesRolesAndListVersion() {
        when(teams.memberships("u1")).thenReturn(Map.of("t1", TopicTeamRole.ADMIN));
        when(versions.current("topics-by-member", "u1")).thenReturn(4L);

        var list = service.topicsByMember("u1");

        assertThat(list.topics()).containsExactly(new TopicMembershipResponse("t1", TopicTeamRole.ADMIN));
        assertThat(list.version()).isEqualTo(4);
    }

    @Test
    @SuppressWarnings("unchecked")
    void memberSet_emitsTheWholeTeamAndAnEntryOfTheMemberList() {
        when(versions.increment("topics-by-member", "u1")).thenReturn(5L);
        when(teams.members("t1")).thenReturn(Map.of("u1", TopicTeamRole.WRITER));

        service.memberSet("t1", "u1", TopicTeamRole.WRITER, 9, AT);

        ArgumentCaptor<Object> team = ArgumentCaptor.forClass(Object.class);
        verify(emitter).emit(eq(TopicQuery.GetTopicTeamQuery.class), any(Predicate.class), team.capture());
        assertThat(team.getValue()).isEqualTo(new TopicTeamResponse("t1",
                List.of(new TopicMemberResponse("u1", TopicTeamRole.WRITER)), 9));

        ArgumentCaptor<EventEnvelope> member = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(emitter).emit(eq(TopicQuery.GetTopicsByMemberQuery.class), any(Predicate.class), member.capture());
        assertThat(member.getValue().sequenceNumber()).isEqualTo(5);
        assertThat(member.getValue().payload())
                .isEqualTo(new TopicsByMemberEventResponse.Joined("t1", TopicTeamRole.WRITER));
    }

    @Test
    @SuppressWarnings("unchecked")
    void deleted_leavesEveryMemberList() {
        when(versions.increment(eq("topics-by-member"), any())).thenReturn(1L);

        service.deleted("t1", List.of("a", "b"), AT);

        ArgumentCaptor<EventEnvelope> events = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(emitter, org.mockito.Mockito.times(2))
                .emit(eq(TopicQuery.GetTopicsByMemberQuery.class), any(Predicate.class), events.capture());
        assertThat(events.getAllValues()).extracting(EventEnvelope::payload)
                .containsOnly(new TopicsByMemberEventResponse.Left("t1"));
    }
}
