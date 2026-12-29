package onon1101.lendingsystem.configuration.security.payload;

import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PayloadConfigurationController {

    private final PayloadTransport transport;

    public PayloadConfigurationController(PayloadTransport transport) {
        this.transport = transport;
    }

    @GetMapping("/api/v1/security/payload-config")
    public ResponseEntity<Map<String, Object>> configuration() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(transport.configuration());
    }
}
