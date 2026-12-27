package com.dyrnq.httpbin.component;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.context.request.ServletWebRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The externally visible URL may only be taken from the {@code X-Forwarded-*}
 * headers when {@code httpbin.proxy-headers.enabled} is on.
 */
class BaseServiceProxyHeadersTest {

    private BaseService service;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest("GET", "/get");
        request.setScheme("http");
        request.setServerName("internal");
        request.setServerPort(8080);
        request.addHeader("Host", "internal:8080");
        response = new MockHttpServletResponse();

        service = new BaseService();
        ReflectionTestUtils.setField(service, "httpServletRequest", request);
        ReflectionTestUtils.setField(service, "httpServletResponse", response);
        ReflectionTestUtils.setField(service, "request", new ServletWebRequest(request, response));

        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    private void enableProxyHeaders() {
        ReflectionTestUtils.setField(service, "proxyHeadersEnabled", true);
    }

    @Test
    void forwardedHeadersAreIgnoredByDefault() {
        request.addHeader("X-Forwarded-Proto", "https");
        request.addHeader("X-Forwarded-Host", "pub.example.com");
        request.addHeader("X-Forwarded-Port", "8443");
        request.addHeader("X-Forwarded-Prefix", "/api");

        assertEquals("http://internal:8080/get", service.getFullURL());
    }

    @Test
    void urlWithoutForwardedHeadersIsUnchanged() {
        enableProxyHeaders();
        assertEquals("http://internal:8080/get", service.getFullURL());
    }

    @Test
    void forwardedProtoReplacesTheSchemeAndDropsThePort() {
        enableProxyHeaders();
        request.addHeader("X-Forwarded-Proto", "https");
        assertEquals("https://internal/get", service.getFullURL());
    }

    @Test
    void forwardedPortIsUsed() {
        enableProxyHeaders();
        request.addHeader("X-Forwarded-Port", "8443");
        assertEquals("http://internal:8443/get", service.getFullURL());
    }

    @Test
    void forwardedHostIsUsed() {
        enableProxyHeaders();
        request.addHeader("X-Forwarded-Host", "pub.example.com");
        assertEquals("http://pub.example.com/get", service.getFullURL());
    }

    @Test
    void forwardedHostMayCarryThePort() {
        enableProxyHeaders();
        request.addHeader("X-Forwarded-Host", "pub.example.com:8443");
        assertEquals("http://pub.example.com:8443/get", service.getFullURL());
    }

    @Test
    void forwardedPrefixIsPrepended() {
        enableProxyHeaders();
        request.addHeader("X-Forwarded-Prefix", "/api");
        assertEquals("http://internal:8080/api/get", service.getFullURL());
    }

    @Test
    void forwardedPrefixIsNotAppliedTwice() {
        enableProxyHeaders();
        request.addHeader("X-Forwarded-Prefix", "/api");
        request.setRequestURI("/api/get");
        assertEquals("http://internal:8080/api/get", service.getFullURL());
    }

    @Test
    void allForwardedHeadersAreCombined() {
        enableProxyHeaders();
        request.addHeader("X-Forwarded-Proto", "https");
        request.addHeader("X-Forwarded-Host", "pub.example.com");
        request.addHeader("X-Forwarded-Port", "8443");
        request.addHeader("X-Forwarded-Prefix", "/api");
        assertEquals("https://pub.example.com:8443/api/get", service.getFullURL());
    }

    @Test
    void queryStringIsKept() {
        enableProxyHeaders();
        request.setQueryString("a=b");
        request.addHeader("X-Forwarded-Prefix", "/api");
        assertEquals("http://internal:8080/api/get?a=b", service.getFullURL());
    }

    @Test
    void redirectTargetCarriesTheForwardedPrefix() {
        enableProxyHeaders();
        request.addHeader("X-Forwarded-Prefix", "/api");
        service.redirectTo("/get", 302);
        assertEquals("/api/get", response.getHeader("Location"));
    }

    @Test
    void absoluteRedirectUsesTheForwardedHost() {
        enableProxyHeaders();
        request.addHeader("X-Forwarded-Proto", "https");
        request.addHeader("X-Forwarded-Host", "pub.example.com");
        request.addHeader("X-Forwarded-Prefix", "/api");
        service.redirectTo("/get", 302, true);
        assertEquals("https://pub.example.com/api/get", response.getHeader("Location"));
    }

    @Test
    void redirectIgnoresForwardedHeadersByDefault() {
        request.addHeader("X-Forwarded-Host", "pub.example.com");
        request.addHeader("X-Forwarded-Prefix", "/api");
        service.redirectTo("/get", 302);
        assertEquals("/get", response.getHeader("Location"));
    }
}
