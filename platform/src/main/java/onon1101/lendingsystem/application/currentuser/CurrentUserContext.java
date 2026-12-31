package onon1101.lendingsystem.application.currentuser;

public record CurrentUserContext(
        long privateUserId,
        String publicUserId,
        String username,
        String email,
        String status) {

    public boolean active() {
        return "active".equals(status);
    }
}
