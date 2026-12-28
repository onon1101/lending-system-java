package onon1101.lendingsystem.security;

import onon1101.lendingsystem.web.security.PublicApi;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.reactive.HandlerMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;

import org.springframework.web.server.ServerWebExchangeDecorator;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

public final class PublicApiMatcher implements ServerWebExchangeMatcher {

    private final ObjectProvider<HandlerMapping> handlerMappings;

    public PublicApiMatcher(ObjectProvider<HandlerMapping> handlerMappings) {
        this.handlerMappings = handlerMappings;
    }

    @Override
    public Mono<MatchResult> matches(ServerWebExchange exchange) {

        Map<String, Object> attributes = new HashMap<>(exchange.getAttributes());

        ServerWebExchange lookupExchange = new ServerWebExchangeDecorator(
                exchange) {
            @Override
            public Map<String, Object> getAttributes() {
                return attributes;
            }
        };

        return Flux
                .fromStream(handlerMappings::orderedStream)
                .concatMap(mapping -> mapping.getHandler(lookupExchange))
                .next()
                .filter(handler -> handler instanceof HandlerMethod method
                        && method.hasMethodAnnotation(PublicApi.class))
                .flatMap(handler -> MatchResult.match())
                .switchIfEmpty(MatchResult.notMatch())
                .onErrorResume(ResponseStatusException.class,
                        error -> MatchResult.notMatch());
    }
}
