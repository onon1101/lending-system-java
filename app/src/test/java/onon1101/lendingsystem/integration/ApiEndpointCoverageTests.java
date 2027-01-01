package onon1101.lendingsystem.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.stream.Collectors;
import onon1101.lendingsystem.integration.support.AbstractApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.reactive.result.method.RequestMappingInfo;
import org.springframework.web.reactive.result.method.annotation.RequestMappingHandlerMapping;

/**
 * Fails when the reviewed business API surface changes unexpectedly. Endpoint behavior belongs in
 * the focused integration test for that feature.
 */
class ApiEndpointCoverageTests extends AbstractApiIntegrationTest {

    private static final Set<String> BUSINESS_API_INVENTORY =
            Set.of(
                    "GET /api/v1/security/payload-config",
                    "POST /api/v1/auth/email-verification/confirm",
                    "POST /api/v1/auth/email-verification/resend",
                    "POST /api/v1/auth/forgot-password",
                    "POST /api/v1/auth/login",
                    "POST /api/v1/auth/logout",
                    "POST /api/v1/auth/refresh",
                    "POST /api/v1/auth/reset-password",
                    "POST /api/v1/borrowers",
                    "GET /api/v1/borrowers",
                    "PATCH /api/v1/borrowers/{borrowerId}",
                    "PUT /api/v1/borrowers/{borrowerId}/account",
                    "GET /api/v1/orders",
                    "POST /api/v1/orders",
                    "POST /api/v1/items/{itemId}/sell",
                    "POST /api/v1/orders/manual",
                    "POST /api/v1/orders/{orderId}/approve",
                    "POST /api/v1/orders/{orderId}/borrow",
                    "POST /api/v1/orders/{orderId}/cancel",
                    "POST /api/v1/orders/{orderId}/reject",
                    "POST /api/v1/orders/{orderId}/return",
                    "GET /api/v1/items/{itemId}/loan-history",
                    "GET /api/v1/public/items",
                    "GET /api/v1/public/items/{itemId}",
                    "DELETE /api/v1/items/{itemId}",
                    "GET /api/v1/items/{itemId}",
                    "GET /api/v1/items",
                    "POST /api/v1/items",
                    "PUT /api/v1/items/{itemId}",
                    "POST /api/v1/users",
                    "GET /api/v1/users/me");

    @org.springframework.beans.factory.annotation.Value("${lending.rustfs.enabled:false}")
    private boolean uploadsEnabled;

    @Autowired
    @Qualifier("requestMappingHandlerMapping") private RequestMappingHandlerMapping mappings;

    @Test
    void businessApiSurfaceMatchesReviewedInventory() {
        Set<String> actual =
                mappings.getHandlerMethods().entrySet().stream()
                        .filter(entry -> isBusinessController(entry.getValue()))
                        .flatMap(entry -> endpoints(entry.getKey()).stream())
                        .collect(Collectors.toSet());

        var expected = new java.util.HashSet<>(BUSINESS_API_INVENTORY);
        if (uploadsEnabled) {
            expected.add("PUT /api/v1/items/{itemId}/cover");
            expected.add("PUT /api/v1/users/me/avatar");
            expected.add("POST /api/v1/items/{itemId}/images");
        }
        assertThat(actual)
                .as("Review the API change and update the business endpoint inventory")
                .containsExactlyInAnyOrderElementsOf(expected);
    }

    private static boolean isBusinessController(HandlerMethod handler) {
        return handler.getBeanType().getPackageName().startsWith("onon1101.lendingsystem")
                && handler.getBeanType().isAnnotationPresent(RestController.class);
    }

    private static Set<String> endpoints(RequestMappingInfo mapping) {
        Set<String> paths =
                mapping.getPatternsCondition().getPatterns().stream()
                        .map(pattern -> pattern.getPatternString())
                        .collect(Collectors.toSet());
        Set<RequestMethod> methods = mapping.getMethodsCondition().getMethods();
        return paths.stream()
                .flatMap(path -> methods.stream().map(method -> method.name() + " " + path))
                .collect(Collectors.toSet());
    }
}
