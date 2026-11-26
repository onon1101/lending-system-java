package onon1101.lendingsystem.infrastructure.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Base64;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.junit.jupiter.api.Test;

class ExternalIdCodecTests {

    @Test
    void producesStableUrlSafeIdsAndRejectsTamperedOrMismatchedIds() throws Exception {
        String key = Base64.getEncoder().encodeToString(new byte[64]);
        var configuration = new ExternalIdConfiguration();
        var codec = configuration.externalIdCodec(key);
        var otherInstance = configuration.externalIdCodec(key);

        String token = codec.encode(Resource.ITEM, Long.MAX_VALUE);
        assertTrue(token.matches("[A-Za-z0-9_-]+"));
        assertEquals(token, otherInstance.encode(Resource.ITEM, Long.MAX_VALUE));
        assertEquals(Long.MAX_VALUE, otherInstance.decode(Resource.ITEM, token));
        assertNotEquals(token, codec.encode(Resource.USER, Long.MAX_VALUE));
        assertThrows(InvalidExternalIdException.class, () -> codec.decode(Resource.USER, token));
        String tampered = (token.startsWith("A") ? "B" : "A") + token.substring(1);
        assertThrows(InvalidExternalIdException.class, () -> codec.decode(Resource.ITEM, tampered));
        assertThrows(
                InvalidExternalIdException.class, () -> codec.decode(Resource.ITEM, token + "="));
    }
}
