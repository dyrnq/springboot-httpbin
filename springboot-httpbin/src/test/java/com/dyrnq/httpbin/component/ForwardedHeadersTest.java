package com.dyrnq.httpbin.component;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ForwardedHeadersTest {

    @Test
    void prefixIsNormalised() {
        assertEquals("", ForwardedHeaders.prefix(null));
        assertEquals("", ForwardedHeaders.prefix(""));
        assertEquals("", ForwardedHeaders.prefix("  "));
        assertEquals("", ForwardedHeaders.prefix("/"));
        assertEquals("/api", ForwardedHeaders.prefix("/api"));
        assertEquals("/api", ForwardedHeaders.prefix("/api/"));
        assertEquals("/api", ForwardedHeaders.prefix("api"));
        assertEquals("/api", ForwardedHeaders.prefix(" /api "));
        assertEquals("/api/v1", ForwardedHeaders.prefix("/api/v1///"));
    }

    @Test
    void onlyTheFirstProxyOfAChainCounts() {
        assertEquals("/api", ForwardedHeaders.prefix("/api,/other"));
        assertEquals("/api", ForwardedHeaders.prefix("/api, /other"));
        assertEquals("example.com", ForwardedHeaders.host("example.com,other.example.com"));
        assertEquals(8443, ForwardedHeaders.parsePort("8443,443"));
    }

    @Test
    void hostDropsThePort() {
        assertNull(ForwardedHeaders.host(null));
        assertNull(ForwardedHeaders.host(""));
        assertEquals("example.com", ForwardedHeaders.host("example.com"));
        assertEquals("example.com", ForwardedHeaders.host("example.com:8443"));
        assertEquals("[::1]", ForwardedHeaders.host("[::1]"));
        assertEquals("[::1]", ForwardedHeaders.host("[::1]:8443"));
    }

    @Test
    void hostPortIsExtracted() {
        assertNull(ForwardedHeaders.hostPort(null));
        assertNull(ForwardedHeaders.hostPort("example.com"));
        assertNull(ForwardedHeaders.hostPort("[::1]"));
        assertNull(ForwardedHeaders.hostPort("example.com:abc"));
        assertEquals(8443, ForwardedHeaders.hostPort("example.com:8443"));
        assertEquals(8443, ForwardedHeaders.hostPort("[::1]:8443"));
    }

    @Test
    void portIsValidated() {
        assertNull(ForwardedHeaders.parsePort(null));
        assertNull(ForwardedHeaders.parsePort(""));
        assertNull(ForwardedHeaders.parsePort("abc"));
        assertNull(ForwardedHeaders.parsePort("0"));
        assertNull(ForwardedHeaders.parsePort("70000"));
        assertEquals(443, ForwardedHeaders.parsePort("443"));
        assertEquals(443, ForwardedHeaders.parsePort(" 443 "));
    }

    @Test
    void defaultPortDependsOnTheScheme() {
        assertEquals(80, ForwardedHeaders.defaultPort("http"));
        assertEquals(443, ForwardedHeaders.defaultPort("https"));
        assertEquals(443, ForwardedHeaders.defaultPort("HTTPS"));
        assertEquals(443, ForwardedHeaders.defaultPort("wss"));
    }

    @Test
    void prefixIsNotAppliedTwice() {
        assertEquals("/get", ForwardedHeaders.applyPrefix("/get", ""));
        assertEquals("/get", ForwardedHeaders.applyPrefix("/get", null));
        assertEquals("/api/get", ForwardedHeaders.applyPrefix("/get", "/api"));
        assertEquals("/api/get", ForwardedHeaders.applyPrefix("/api/get", "/api"));
        assertEquals("/api", ForwardedHeaders.applyPrefix("/api", "/api"));
        assertEquals("/api/v1/get", ForwardedHeaders.applyPrefix("/api/v1/get", "/api"));
    }

    @Test
    void baseUrlOmitsTheDefaultPort() {
        assertEquals("http://example.com", ForwardedHeaders.baseUrl("http", "example.com", 80));
        assertEquals("https://example.com", ForwardedHeaders.baseUrl("https", "example.com", 443));
        assertEquals("http://example.com", ForwardedHeaders.baseUrl("http", "example.com", null));
        assertEquals("http://example.com:8080", ForwardedHeaders.baseUrl("http", "example.com", 8080));
        assertEquals("https://example.com:8443", ForwardedHeaders.baseUrl("https", "example.com", 8443));
    }
}
