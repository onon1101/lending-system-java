package onon1101.lendingsystem.infrastructure.security;

import com.google.crypto.tink.DeterministicAead;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.Objects;

public class ExternalIdCodec {

    private static final Base64.Encoder ENCODER = Base64
            .getUrlEncoder()
            .withoutPadding();

    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final DeterministicAead encryption;

    public ExternalIdCodec(DeterministicAead encryption) {
        this.encryption = Objects.requireNonNull(encryption);
    }

    public String encode(Resource resource, long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("ID must be positive.");
        }

        byte[] plaintext = ByteBuffer
                .allocate(Long.BYTES)
                .putLong(id)
                .array();

        try {
            return ENCODER.encodeToString(
                    encryption.encryptDeterministically(plaintext,
                            resource.context));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Failed to encode external ID.",
                    exception);
        }
    }

    public long decode(Resource resource, String token) {
        if (token == null || token.isEmpty() || token.length() > 64) {
            throw new InvalidExternalIdException();
        }

        final byte[] plaintext;

        try {
            byte[] ciphertext = DECODER.decode(token);

            if (!ENCODER
                    .encodeToString(ciphertext)
                    .equals(token)) {
                throw new InvalidExternalIdException();
            }

            plaintext = encryption.decryptDeterministically(ciphertext,
                    resource.context);
        } catch (GeneralSecurityException |
                 IllegalArgumentException exception) {
            throw new InvalidExternalIdException(exception);
        }

        if (plaintext.length != Long.BYTES) {
            throw new InvalidExternalIdException();
        }

        long id = ByteBuffer
                .wrap(plaintext)
                .getLong();
        if (id <= 0) {
            throw new InvalidExternalIdException();
        }

        return id;
    }

    public enum Resource {
        USER("user"),
        BORROWER("borrower"),
        ITEM("item"),
        ITEM_MEDIA("item-media"),
        LOAN("loan"),
        LOAN_MEDIA("loan-media");

        private final byte[] context;

        Resource(String type) {
            context = ("lending-system:external-id:v1:" + type).getBytes(
                    StandardCharsets.UTF_8);
        }
    }
}
