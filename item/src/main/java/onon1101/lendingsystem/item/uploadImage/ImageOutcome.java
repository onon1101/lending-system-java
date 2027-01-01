package onon1101.lendingsystem.item.uploadImage;

import onon1101.lendingsystem.application.audit.AuditDecision;

public record ImageOutcome(
        int index, String imageId, Integer sortOrder, String imageUrl, String errorCode)
        implements AuditDecision {
    public boolean auditSucceeded() {
        return errorCode == null;
    }

    public String auditReason() {
        return errorCode;
    }
}
