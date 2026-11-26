package onon1101.lendingsystem.infrastructure.security;

import com.google.crypto.tink.DeterministicAead;
import com.google.crypto.tink.InsecureSecretKeyAccess;
import com.google.crypto.tink.KeysetHandle;
import com.google.crypto.tink.RegistryConfiguration;
import com.google.crypto.tink.daead.AesSivKey;
import com.google.crypto.tink.daead.AesSivParameters;
import com.google.crypto.tink.daead.DeterministicAeadConfig;
import com.google.crypto.tink.util.SecretBytes;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ExternalIdConfiguration {

    @Bean
    public ExternalIdCodec externalIdCodec(
            @Value("${lending.external-id.key-base64}") String keyBase64)
            throws GeneralSecurityException {
        byte[] keyBytes = Base64.getDecoder().decode(keyBase64);
        try {
            var parameters =
                    AesSivParameters.builder()
                            .setKeySizeBytes(64)
                            .setVariant(AesSivParameters.Variant.NO_PREFIX)
                            .build();
            var key =
                    AesSivKey.builder()
                            .setParameters(parameters)
                            .setKeyBytes(
                                    SecretBytes.copyFrom(keyBytes, InsecureSecretKeyAccess.get()))
                            .build();
            var keyset =
                    KeysetHandle.newBuilder()
                            .addEntry(KeysetHandle.importKey(key).withFixedId(1).makePrimary())
                            .build();
            DeterministicAeadConfig.register();
            return new ExternalIdCodec(
                    keyset.getPrimitive(RegistryConfiguration.get(), DeterministicAead.class));
        } finally {
            Arrays.fill(keyBytes, (byte) 0);
        }
    }
}
