package onon1101.lendingsystem.configuration.security.payload;

import java.nio.charset.StandardCharsets;
import onon1101.lendingsystem.web.response.ApiResponse;
import org.reactivestreams.Publisher;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.http.codec.multipart.Part;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebExchangeDecorator;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import org.springframework.web.server.adapter.DefaultServerWebExchange;
import org.springframework.web.server.i18n.AcceptHeaderLocaleContextResolver;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;

/**
 * Runs before Spring Security so authentication failures are also encrypted after a valid envelope.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class PayloadWebFilter implements WebFilter {
    private final PayloadTransport transport;
    private final ObjectMapper mapper;
    private final ServerCodecConfigurer codecs;

    public PayloadWebFilter(
            PayloadTransport transport, ObjectMapper mapper, ServerCodecConfigurer codecs) {
        this.transport = transport;
        this.mapper = mapper;
        this.codecs = codecs;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();
        if (!transport.enabled()
                || !path.startsWith("/api/")
                || (path.equals(PayloadTransport.CONFIG_PATH)
                        && request.getMethod() == HttpMethod.GET)
                || request.getMethod() == HttpMethod.OPTIONS) {
            return chain.filter(exchange);
        }

        boolean bodyless =
                request.getMethod() == HttpMethod.GET || request.getMethod() == HttpMethod.HEAD;
        Mono<String> wire;
        if (bodyless) {
            String header = request.getHeaders().getFirst(PayloadTransport.ENVELOPE_HEADER);
            wire =
                    header == null || header.length() > 16384
                            ? Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST))
                            : Mono.just(header);
        } else {
            MediaType type = request.getHeaders().getContentType();
            if (type == null || !PayloadTransport.JOSE.isCompatibleWith(type)) {
                return failure(
                        exchange.getResponse(),
                        new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE));
            }
            wire =
                    bytes(request.getBody(), transport.maxWireBytes())
                            .map(body -> new String(body, StandardCharsets.UTF_8));
        }

        return wire.flatMap(value -> transport.open(value, request))
                .flatMap(
                        opened -> {
                            if (bodyless
                                    && (opened.body().length != 0
                                            || opened.contentType() != null)) {
                                return failure(
                                        exchange.getResponse(),
                                        new ResponseStatusException(HttpStatus.BAD_REQUEST));
                            }
                            ServerHttpResponse response =
                                    protectedResponse(
                                            exchange.getResponse(),
                                            opened,
                                            bodyless && request.getMethod() == HttpMethod.HEAD);
                            ServerHttpRequest plaintext =
                                    plaintextRequest(request, opened, response);
                            // mutate().request() alone retains the original exchange's cached
                            // multipart reader.
                            // Parse against restored headers/body and explicitly clean up any
                            // temporary parts.
                            DefaultServerWebExchange parsed =
                                    new DefaultServerWebExchange(
                                            plaintext,
                                            response,
                                            ignored -> exchange.getSession(),
                                            codecs,
                                            new AcceptHeaderLocaleContextResolver());
                            ServerWebExchange protectedExchange =
                                    new ServerWebExchangeDecorator(
                                            exchange.mutate()
                                                    .request(plaintext)
                                                    .response(response)
                                                    .build()) {
                                        @Override
                                        public Mono<MultiValueMap<String, Part>>
                                                getMultipartData() {
                                            return parsed.getMultipartData();
                                        }

                                        @Override
                                        public Mono<MultiValueMap<String, String>> getFormData() {
                                            return parsed.getFormData();
                                        }

                                        @Override
                                        public Mono<Void> cleanupMultipart() {
                                            return parsed.cleanupMultipart();
                                        }
                                    };
                            return Mono.usingWhen(
                                    Mono.just(parsed),
                                    ignored ->
                                            transport
                                                    .claim(opened)
                                                    .then(
                                                            Mono.defer(
                                                                    () ->
                                                                            chain.filter(
                                                                                    protectedExchange)))
                                                    .onErrorResume(
                                                            error -> failure(response, error)),
                                    DefaultServerWebExchange::cleanupMultipart);
                        })
                .onErrorResume(error -> failure(exchange.getResponse(), error));
    }

    private ServerHttpRequest plaintextRequest(
            ServerHttpRequest request,
            PayloadTransport.Opened opened,
            ServerHttpResponse response) {
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(request.getHeaders());
        headers.remove(PayloadTransport.ENVELOPE_HEADER);
        headers.remove(HttpHeaders.CONTENT_TYPE);
        headers.remove(HttpHeaders.CONTENT_LENGTH);
        headers.remove(HttpHeaders.TRANSFER_ENCODING);
        if (opened.contentType() != null) headers.setContentType(opened.contentType());
        if (opened.body().length > 0) headers.setContentLength(opened.body().length);
        return new ServerHttpRequestDecorator(request) {
            @Override
            public HttpHeaders getHeaders() {
                return HttpHeaders.readOnlyHttpHeaders(headers);
            }

            @Override
            public Flux<DataBuffer> getBody() {
                return opened.body().length == 0
                        ? Flux.empty()
                        : Flux.defer(() -> Flux.just(response.bufferFactory().wrap(opened.body())));
            }
        };
    }

    private ServerHttpResponse protectedResponse(
            ServerHttpResponse delegate, PayloadTransport.Opened opened, boolean head) {
        return new ServerHttpResponseDecorator(delegate) {
            @Override
            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                return bytes(body, transport.maxBodyBytes())
                        .flatMap(
                                plaintext -> {
                                    int status =
                                            getStatusCode() == null ? 200 : getStatusCode().value();
                                    getHeaders().setCacheControl("no-store");
                                    getHeaders().remove(HttpHeaders.ETAG);
                                    getHeaders().remove(HttpHeaders.CONTENT_LENGTH);
                                    getHeaders().remove(HttpHeaders.CONTENT_ENCODING);
                                    if (head || status == 204 || status == 304) {
                                        return getDelegate().setComplete();
                                    }
                                    String contentType =
                                            getHeaders().getFirst(HttpHeaders.CONTENT_TYPE);
                                    return transport
                                            .seal(opened, status, contentType, plaintext)
                                            .flatMap(
                                                    encrypted -> {
                                                        getHeaders()
                                                                .setContentType(
                                                                        PayloadTransport.JOSE);
                                                        getHeaders()
                                                                .setContentLength(encrypted.length);
                                                        return getDelegate()
                                                                .writeWith(
                                                                        Mono.just(
                                                                                bufferFactory()
                                                                                        .wrap(
                                                                                                encrypted)));
                                                    });
                                });
            }

            @Override
            public Mono<Void> writeAndFlushWith(
                    Publisher<? extends Publisher<? extends DataBuffer>> body) {
                // REST bodies are bounded; event streams are intentionally not supported by this
                // transport.
                return writeWith(Flux.from(body).concatMap(publisher -> publisher));
            }

            @Override
            public Mono<Void> setComplete() {
                return writeWith(Flux.empty());
            }
        };
    }

    private Mono<Void> failure(ServerHttpResponse response, Throwable error) {
        if (response.isCommitted()) return Mono.error(error);
        HttpStatus status =
                error instanceof DataBufferLimitException
                        ? HttpStatus.CONTENT_TOO_LARGE
                        : error instanceof ResponseStatusException rejection
                                ? HttpStatus.valueOf(rejection.getStatusCode().value())
                                : HttpStatus.INTERNAL_SERVER_ERROR;
        String code =
                switch (status) {
                    case BAD_REQUEST, UNSUPPORTED_MEDIA_TYPE -> "Payload.Invalid";
                    case CONFLICT -> "Payload.Replayed";
                    case CONTENT_TOO_LARGE -> "Payload.TooLarge";
                    case SERVICE_UNAVAILABLE -> "Payload.Unavailable";
                    default -> "System.InternalServerError";
                };
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().setCacheControl("no-store");
        response.getHeaders().remove(HttpHeaders.CONTENT_LENGTH);
        byte[] body = mapper.writeValueAsBytes(ApiResponse.failure(status, code));
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
    }

    private static Mono<byte[]> bytes(Publisher<? extends DataBuffer> body, int limit) {
        return DataBufferUtils.join(body, limit)
                .map(
                        buffer -> {
                            try {
                                byte[] bytes = new byte[buffer.readableByteCount()];
                                buffer.read(bytes);
                                return bytes;
                            } finally {
                                DataBufferUtils.release(buffer);
                            }
                        })
                .defaultIfEmpty(new byte[0]);
    }
}
