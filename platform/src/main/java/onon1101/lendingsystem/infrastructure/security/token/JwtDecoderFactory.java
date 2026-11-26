package onon1101.lendingsystem.infrastructure.security.token;

import javax.crypto.SecretKey;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.infrastructure.security.InvalidExternalIdException;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

@Component
public class JwtDecoderFactory {

    private final SecretKey secretKey;

    private final ExternalIdCodec externalIds;

    public JwtDecoderFactory(SecretKey secretKey, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.secretKey = secretKey;
    }

    public JwtDecoder create(TokenProperties properties) {
        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withSecretKey(secretKey).macAlgorithm(MacAlgorithm.HS256).build();

        OAuth2TokenValidator<Jwt> issuerValidator =
                JwtValidators.createDefaultWithIssuer(properties.issuer());

        OAuth2TokenValidator<Jwt> purposeValidator =
                new JwtClaimValidator<>("purpose", properties.purpose()::equals);

        OAuth2TokenValidator<Jwt> subjectValidator =
                new JwtClaimValidator<String>("sub", this::isUserExternalId);
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        issuerValidator, purposeValidator, subjectValidator));

        return decoder;
    }

    private boolean isUserExternalId(String subject) {
        try {
            externalIds.decode(Resource.USER, subject);
            return true;
        } catch (InvalidExternalIdException exception) {
            return false;
        }
    }
}
