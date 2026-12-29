package onon1101.lendingsystem.configuration.security;

import onon1101.lendingsystem.auth.login.token.AccessTokenProperties;
import onon1101.lendingsystem.infrastructure.security.token.JwtDecoderProvider;
import onon1101.lendingsystem.security.PublicApiMatcher;
import onon1101.lendingsystem.web.context.RequestContextFilter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.web.reactive.HandlerMapping;
import reactor.core.publisher.Mono;

@Configuration(proxyBeanMethods = false)
@PropertySource("classpath:swagger-defaults.properties")
public class SecurityConfiguration {

    @Bean
    SecurityWebFilterChain securityFilterChain(
            ServerHttpSecurity http,
            JwtDecoderProvider decoderProvider,
            Environment environment,
            ObjectProvider<HandlerMapping> handlerMappings) {

        JwtDecoder accessTokenDecoder = decoderProvider.getDecoder(AccessTokenProperties.PURPOSE);

        ReactiveJwtDecoder reactiveAccessTokenDecoder =
                token -> Mono.fromCallable(() -> accessTokenDecoder.decode(token));

        return http.csrf(csrf -> csrf.disable())
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .addFilterBefore(
                        new RequestContextFilter(), SecurityWebFiltersOrder.REACTOR_CONTEXT)
                .authorizeExchange(
                        authorize -> {
                            var swaggerPaths =
                                    authorize.pathMatchers(
                                            "/swagger-ui",
                                            "/swagger-ui.html",
                                            "/swagger-ui/**",
                                            "/v3/api-docs",
                                            "/v3/api-docs/**",
                                            "/v3/api-docs.yaml");

                            if (environment.acceptsProfiles(Profiles.of("dev"))) {
                                swaggerPaths.permitAll();
                            } else {
                                swaggerPaths.denyAll();
                            }

                            authorize
                                    .pathMatchers(
                                            org.springframework.http.HttpMethod.GET,
                                            "/api/v1/security/payload-config")
                                    .permitAll()
                                    .pathMatchers("/actuator/health", "/actuator/health/**")
                                    .permitAll()
                                    .matchers(new PublicApiMatcher(handlerMappings))
                                    .permitAll()
                                    .anyExchange()
                                    .authenticated();
                        })
                .oauth2ResourceServer(
                        resourceServer ->
                                resourceServer.jwt(
                                        jwt -> jwt.jwtDecoder(reactiveAccessTokenDecoder)))
                .build();
    }
}
