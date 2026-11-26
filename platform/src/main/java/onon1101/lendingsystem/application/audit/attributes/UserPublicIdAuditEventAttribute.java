package onon1101.lendingsystem.application.audit.attributes;

public class UserPublicIdAuditEventAttribute implements AuditEventAttribute {

    public UserPublicIdAuditEventAttribute(String publicUserId) {
        this.value = publicUserId;
    }

    private final String value;

    @Override
    public String Key() {
        return "publicUserIdRef";
    }

    @Override
    public String Value() {
        return value;
    }
}
