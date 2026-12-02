package com.joutio.theme.application.service;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.theme.domain.model.TopicMemberResponse;
import com.joutio.theme.domain.model.TopicMembershipResponse;
import com.joutio.theme.domain.model.TopicTeamResponse;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.model.TopicsByMemberEventResponse;
import com.joutio.theme.domain.model.TopicsByMemberResponse;
import com.joutio.theme.domain.port.out.ListVersionPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import com.joutio.theme.domain.query.TopicQuery.GetTopicTeamQuery;
import com.joutio.theme.domain.query.TopicQuery.GetTopicsByMemberQuery;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collection;

/**
 * L'équipe d'un sujet ({@link GetTopicTeamQuery}) et les sujets d'un membre ({@link GetTopicsByMemberQuery}) en
 * ressources : lecture, et émission de chaque changement.
 *
 * <p>L'équipe est émise en entier, versionnée par la séquence du sujet ; la liste d'un membre émet ses entrées et
 * sorties, versionnées par son compteur. Appelé par la projection, dans sa transaction, après l'écriture de l'équipe :
 * les émissions partent au commit de l'unité de travail.</p>
 */
@Service
public class TopicTeamService {

    static final String TOPICS_BY_MEMBER = "topics-by-member";

    private final TopicTeamRepositoryPort teams;
    private final TopicRepositoryPort topics;
    private final ListVersionPort versions;
    private final QueryUpdateEmitter emitter;

    public TopicTeamService(TopicTeamRepositoryPort teams, TopicRepositoryPort topics, ListVersionPort versions,
                            QueryUpdateEmitter emitter) {
        this.teams = teams;
        this.topics = topics;
        this.versions = versions;
        this.emitter = emitter;
    }

    /** L'équipe du sujet, {@code null} s'il n'existe pas. */
    public @Nullable TopicTeamResponse team(String topicId) {
        return topics.findById(topicId)
                .map(topic -> new TopicTeamResponse(topicId, members(topicId), topic.version()))
                .orElse(null);
    }

    public TopicsByMemberResponse topicsByMember(String userId) {
        return new TopicsByMemberResponse(userId, teams.memberships(userId).entrySet().stream()
                .map(membership -> new TopicMembershipResponse(membership.getKey(), membership.getValue()))
                .toList(), versions.current(TOPICS_BY_MEMBER, userId));
    }

    /** Un membre entre dans l'équipe (création : le créateur), ou y change de rôle. */
    public void memberSet(String topicId, String userId, TopicTeamRole role, long sequence, Instant at) {
        emitTeam(topicId, sequence);
        emitMembership(userId, at, new TopicsByMemberEventResponse.Joined(topicId, role));
    }

    /** Un membre quitte l'équipe. */
    public void memberRemoved(String topicId, String userId, long sequence, Instant at) {
        emitTeam(topicId, sequence);
        emitMembership(userId, at, new TopicsByMemberEventResponse.Left(topicId));
    }

    private void emitTeam(String topicId, long sequence) {
        emitter.emit(GetTopicTeamQuery.class, query -> query.topicId().equals(topicId),
                new TopicTeamResponse(topicId, members(topicId), sequence));
    }

    private java.util.List<TopicMemberResponse> members(String topicId) {
        return teams.members(topicId).entrySet().stream()
                .map(member -> new TopicMemberResponse(member.getKey(), member.getValue()))
                .toList();
    }

    /** Le sujet est supprimé : il sort de la liste de chacun de ses membres (son équipe suit la ressource du sujet). */
    public void deleted(String topicId, Collection<String> memberIds, Instant at) {
        memberIds.forEach(userId -> emitMembership(userId, at, new TopicsByMemberEventResponse.Left(topicId)));
    }

    private void emitMembership(String userId, Instant at, TopicsByMemberEventResponse event) {
        long version = versions.increment(TOPICS_BY_MEMBER, userId);
        emitter.emit(GetTopicsByMemberQuery.class, query -> query.userId().equals(userId),
                EventEnvelope.of(userId, version, at, event));
    }
}
