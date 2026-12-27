package com.dyrnq.httpbin.component;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * Reactive (WebFlux) port of the servlet
 * {@code com.dyrnq.httpbin.component.AccessControlAllowFilter}.
 *
 * <p>Spring Boot auto-registers any {@link WebFilter} bean for all
 * request paths, so — unlike the servlet version, which needs an
 * explicit {@code FilterRegistrationBean} — no extra wiring is
 * required here.
 *
 * <p>Header semantics are identical to the servlet filter:
 * <ul>
 *   <li>a request carrying an {@code Origin} header gets that origin
 *       reflected back, plus
 *       {@code Access-Control-Allow-Credentials: true};</li>
 *   <li>a request without {@code Origin} gets the wildcard
 *       {@code Access-Control-Allow-Origin: *};</li>
 *   <li>{@code Vary: Origin} is always sent so shared caches do not
 *       serve one origin's response to another;</li>
 *   <li>{@code OPTIONS} preflights are answered here with the allowed
 *       methods and the requested headers, and never reach the
 *       handler chain.</li>
 * </ul>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AccessControlAllowFilter implements WebFilter {

    private static final String ALLOWED_METHODS = "GET, POST, PUT, PATCH, DELETE, HEAD, OPTIONS";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        HttpHeaders responseHeaders = exchange.getResponse().getHeaders();
        responseHeaders.add(HttpHeaders.VARY, HttpHeaders.ORIGIN);

        String origin = exchange.getRequest().getHeaders().getFirst(HttpHeaders.ORIGIN);
        if (origin != null && !origin.isEmpty()) {
            // Reflect the origin rather than sending the wildcard: the CORS
            // spec forbids combining "*" with Access-Control-Allow-Credentials,
            // and browsers reject credentialed responses sent that way.
            responseHeaders.set(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin);
            responseHeaders.set(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true");
        } else {
            responseHeaders.set(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "*");
        }

        if (HttpMethod.OPTIONS.equals(exchange.getRequest().getMethod())) {
            responseHeaders.set(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, ALLOWED_METHODS);
            String requestedHeaders = exchange.getRequest().getHeaders()
                    .getFirst(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS);
            responseHeaders.set(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS,
                    requestedHeaders != null ? requestedHeaders : "*");
            responseHeaders.set(HttpHeaders.ACCESS_CONTROL_MAX_AGE, "86400");
            exchange.getResponse().setStatusCode(HttpStatus.OK);
            return exchange.getResponse().writeWith(Mono.just(exchange.getResponse()
                    .bufferFactory()
                    .wrap("ok\n".getBytes(StandardCharsets.UTF_8))));
        }

        return chain.filter(exchange);
    }
}
