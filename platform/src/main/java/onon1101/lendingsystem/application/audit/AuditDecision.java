package onon1101.lendingsystem.application.audit;

/** Business outcomes returned without an exception or the shared Result wrapper. */
public interface AuditDecision {
    boolean auditSucceeded();

    String auditReason();
}
