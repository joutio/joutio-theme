package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class TopicTeamRepositoryAdapter implements TopicTeamRepositoryPort {
    private final JdbcTemplate jdbc;

    public TopicTeamRepositoryAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, TopicTeamRole> members(String topicId) {
        Map<String, TopicTeamRole> result = new LinkedHashMap<>();
        jdbc.query(
                "SELECT creator_id FROM topic_entry WHERE topic_id = ?",
                rs -> {
                    result.put(rs.getString(1), TopicTeamRole.CREATOR);
                },
                topicId);
        jdbc.query(
                "SELECT user_id, role FROM topic_team_member WHERE topic_id = ? ORDER BY user_id",
                rs -> {
                    result.putIfAbsent(rs.getString(1), TopicTeamRole.valueOf(rs.getString(2)));
                },
                topicId);
        return result;
    }

    public void setMember(String topicId, String userId, TopicTeamRole role) {
        jdbc.update(
                "INSERT INTO topic_team_member(topic_id,user_id,role) VALUES (?,?,?) ON"
                        + " CONFLICT(topic_id,user_id) DO UPDATE SET role=excluded.role",
                topicId,
                userId,
                role.name());
    }

    public void removeMember(String topicId, String userId) {
        jdbc.update(
                "DELETE FROM topic_team_member WHERE topic_id=? AND user_id=?", topicId, userId);
    }

    public Map<String, TopicTeamRole> memberships(String userId) {
        Map<String, TopicTeamRole> result = new LinkedHashMap<>();
        jdbc.query(
                "SELECT topic_id FROM topic_entry WHERE creator_id = ? ORDER BY updated_at DESC NULLS LAST, topic_id",
                rs -> {
                    result.put(rs.getString(1), TopicTeamRole.CREATOR);
                },
                userId);
        jdbc.query(
                "SELECT m.topic_id, m.role FROM topic_team_member m JOIN topic_entry t ON t.topic_id = m.topic_id"
                        + " WHERE m.user_id = ? ORDER BY t.updated_at DESC NULLS LAST, m.topic_id",
                rs -> {
                    result.putIfAbsent(rs.getString(1), TopicTeamRole.valueOf(rs.getString(2)));
                },
                userId);
        return result;
    }
}
