package com.joutio.theme.application.entity;

import com.joutio.theme.application.aggregate.QuestionReportThreadAggregate;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.model.QuestionReportStatus;
import org.jmolecules.ddd.types.Entity;

/** Un signalement du fil : son signalant et son statut, ce que jugent les règles du fil. */
public class QuestionReportEntity implements Entity<QuestionReportThreadAggregate, QuestionReportIdentifier> {

    private final QuestionReportIdentifier id;
    private final PlayerIdentifier reporterId;
    private QuestionReportStatus status;

    public QuestionReportEntity(QuestionReportIdentifier id, PlayerIdentifier reporterId) {
        this.id = id;
        this.reporterId = reporterId;
        this.status = QuestionReportStatus.OPEN;
    }

    @Override
    public QuestionReportIdentifier getId() {
        return id;
    }

    public boolean isOpen() {
        return status == QuestionReportStatus.OPEN;
    }

    public boolean isOpenBy(PlayerIdentifier playerId) {
        return isOpen() && reporterId.equals(playerId);
    }

    public void resolve() {
        status = QuestionReportStatus.RESOLVED;
    }

    public void dismiss() {
        status = QuestionReportStatus.DISMISSED;
    }

    /** Une entité se reconnaît à son identité. */
    @Override
    public boolean equals(Object other) {
        return other instanceof QuestionReportEntity entity && id.equals(entity.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
