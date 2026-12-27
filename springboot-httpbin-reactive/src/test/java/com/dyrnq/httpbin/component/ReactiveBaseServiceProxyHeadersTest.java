package com.dyrnq.httpbin.component;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ServerWebExchange;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The externally visible URL may only be taken from the {@code X-Forwarded-*}
 * headers when {@code httpbin.proxy-headers.enabled} is on.
 */
class ReactiveBaseServiceProxyHeadersTest {

    private ReactiveBaseService service;

    @BeforeEach
    void setUp() {
        service = new ReactiveBaseService();
    }

    private void enableProxyHeaders() {
        ReflectionTestUtils.setField(service, "proxyHeadersEnabled", true);
    }

    private ServerWebExchange exchange(String... headers) {
        MockServerHttpRequest.BaseBuilder<?> builder = MockServerHttpRequest.get("http://internal:8080/get");
        for (int i = 0; i < headers.length; i += 2) {
            builder = builder.header(headers[i], headers[i + 1]);
        }
        return MockServerWebExchange.from(builder.build());
    }

    @Test
    void forwardedHeadersAreIgnoredByDefault() {
        ServerWebExchange exchange = exchange(
                "X-Forwarded-Proto", "https",
                "X-Forwarded-Host", "pub.example.com",
                "X-Forwarded-Port", "8443",
                "X-Forwarded-Prefix", "/api");

        assertEquals("http://internal:8080/get", service.getFullURL(exchange));
    }

    @Test
    void urlWithoutForwardedHeadersIsUnchanged() {
        enableProxyHeaders();
        assertEquals("http://internal:8080/get", service.getFullURL(exchange()));
    }

    @Test
    void forwardedProtoReplacesTheSchemeAndDropsThePort() {
        enableProxyHeaders();
        assertEquals("https://internal/get",
                service.getFullURL(exchange("X-Forwarded-Proto", "https")));
    }

    @Test
    void forwardedPortIsUsed() {
        enableProxyHeaders();
        assertEquals("http://internal:8443/get",
                service.getFullURL(exchange("X-Forwarded-Port", "8443")));
    }

    @Test
    void forwardedHostIsUsed() {
        enableProxyHeaders();
        assertEquals("http://pub.example.com/get",
                service.getFullURL(exchange("X-Forwarded-Host", "pub.example.com")));
    }

    @Test
    void forwardedHostMayCarryThePort() {
        enableProxyHeaders();
        assertEquals("http://pub.example.com:8443/get",
                service.getFullURL(exchange("X-Forwarded-Host", "pub.example.com:8443")));
    }

    @Test
    void forwardedPrefixIsPrepended() {
        enableProxyHeaders();
        assertEquals("http://internal:8080/api/get",
                service.getFullURL(exchange("X-Forwarded-Prefix", "/api")));
    }

    @Test
    void forwardedPrefixIsNotAppliedTwice() {
        enableProxyHeaders();
        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("http://internal:8080/api/get")
                        .header("X-Forwarded-Prefix", "/api").build());
        assertEquals("http://internal:8080/api/get", service.getFullURL(exchange));
    }

    @Test
    void allForwardedHeadersAreCombined() {
        enableProxyHeaders();
        ServerWebExchange exchange = exchange(
                "X-Forwarded-Proto", "https",
                "X-Forwarded-Host", "pub.example.com",
                "X-Forwarded-Port", "8443",
                "X-Forwarded-Prefix", "/api");
        assertEquals("https://pub.example.com:8443/api/get", service.getFullURL(exchange));
    }

    @Test
    void queryStringIsKept() {
        enableProxyHeaders();
        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("http://internal:8080/get?a=b")
                        .header("X-Forwarded-Prefix", "/api").build());
        assertEquals("http://internal:8080/api/get?a=b", service.getFullURL(exchange));
    }

    @Test
    void redirectTargetCarriesTheForwardedPrefix() {
        enableProxyHeaders();
        ServerWebExchange exchange = exchange("X-Forwarded-Prefix", "/api");
        service.redirectTo(exchange, "/get", HttpStatus.FOUND.value()).block();
        assertEquals("/api/get", exchange.getResponse().getHeaders().getFirst("Location"));
    }

    @Test
    void absoluteRedirectUsesTheForwardedHost() {
        enableProxyHeaders();
        ServerWebExchange exchange = exchange(
                "X-Forwarded-Proto", "https",
                "X-Forwarded-Host", "pub.example.com",
                "X-Forwarded-Prefix", "/api");
        service.redirectTo(exchange, "/get", HttpStatus.FOUND.value(), true).block();
        assertEquals("https://pub.example.com/api/get", exchange.getResponse().getHeaders().getFirst("Location"));
    }

    @Test
    void redirectIgnoresForwardedHeadersByDefault() {
        ServerWebExchange exchange = exchange(
                "X-Forwarded-Host", "pub.example.com",
                "X-Forwarded-Prefix", "/api");
        service.redirectTo(exchange, "/get", HttpStatus.FOUND.value()).block();
        assertEquals("/get", exchange.getResponse().getHeaders().getFirst("Location"));
    }
}
