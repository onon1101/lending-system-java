package onon1101.lendingsystem.auth.emailVerificationResend;

@org.springframework.modulith.NamedInterface("contracts")
public record EmailVerificationAccount(String publicUserId, String username, String email) {}
