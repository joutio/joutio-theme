package com.joutio.theme.infrastructure.out.persistence.entity;

import com.joutio.microservice.core.domain.model.search.FieldType;
import com.joutio.microservice.core.domain.model.search.Searchable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

/** Vue {@code workshop_topic} : une ligne par sujet et par membre de son équipe (« Mes sujets »). */
@Getter
@Entity
@Immutable
@Table(name = "workshop_topic")
@IdClass(WorkshopTopicKey.class)
public class WorkshopTopicJpaEntity {

    @Id
    @Column(name = "topic_id")
    private String topicId;

    @Id
    @Searchable(type = FieldType.STRING)
    @Column(name = "member_id")
    private String memberId;

    @Column(name = "role")
    private String role;

    @Searchable(type = FieldType.STRING)
    @Column(name = "status")
    private String status;

    @Searchable(type = FieldType.STRING)
    @Column(name = "name_fr")
    private String nameFr;

    @Searchable(type = FieldType.DATE)
    @Column(name = "updated_at")
    private Instant updatedAt;
}
