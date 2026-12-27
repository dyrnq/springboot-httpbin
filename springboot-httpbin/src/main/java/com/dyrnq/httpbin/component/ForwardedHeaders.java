package com.dyrnq.httpbin.component;

/**
 * Interprets the {@code X-Forwarded-*} headers a reverse proxy puts in front
 * of the application.
 *
 * <p>The rules follow Spring's own {@code ForwardedHeaderUtils}:
 * <ul>
 *   <li>{@code X-Forwarded-Proto} replaces the scheme and invalidates the
 *       port the request arrived on — the default port of the new scheme
 *       applies instead;</li>
 *   <li>a port embedded in {@code X-Forwarded-Host} is honoured;</li>
 *   <li>{@code X-Forwarded-Port} always wins;</li>
 *   <li>{@code X-Forwarded-Prefix} is the path the proxy stripped off the
 *       request before forwarding it.</li>
 * </ul>
 *
 * <p>Only the first proxy of a chain is of interest, so a comma separated
 * header value is truncated at the first comma.
 *
 * <p>None of this is trustworthy unless a proxy in front of the application
 * overwrites these headers — a client could otherwise pretend to be any
 * host. It is therefore opt-in through the
 * {@code httpbin.proxy-headers.enabled} property.
 */
public final class ForwardedHeaders {

    public static final String PROTO = "X-Forwarded-Proto";
    public static final String HOST = "X-Forwarded-Host";
    public static final String PORT = "X-Forwarded-Port";
    public static final String PREFIX = "X-Forwarded-Prefix";

    private ForwardedHeaders() {
    }

    /**
     * The path prefix the proxy stripped off the request, normalised to start
     * with a slash and to carry no trailing slash. Empty when there is no
     * usable prefix.
     */
    public static String prefix(String rawPrefix) {
        String prefix = firstValue(rawPrefix);
        if (prefix == null) {
            return "";
        }
        while (prefix.endsWith("/")) {
            prefix = prefix.substring(0, prefix.length() - 1);
        }
        if (prefix.isEmpty()) {
            return "";
        }
        return prefix.startsWith("/") ? prefix : "/" + prefix;
    }

    /**
     * The host part of an {@code X-Forwarded-Host} value, without the port.
     * {@code null} when the header carries no usable host.
     */
    public static String host(String rawHost) {
        String host = firstValue(rawHost);
        if (host == null) {
            return null;
        }
        int portSeparator = host.lastIndexOf(':');
        if (portSeparator > host.lastIndexOf(']')) {
            host = host.substring(0, portSeparator);
        }
        return host.isEmpty() ? null : host;
    }

    /**
     * The port embedded in an {@code X-Forwarded-Host} value, or {@code null}
     * when the value carries no port.
     */
    public static Integer hostPort(String rawHost) {
        String host = firstValue(rawHost);
        if (host == null) {
            return null;
        }
        int portSeparator = host.lastIndexOf(':');
        if (portSeparator <= host.lastIndexOf(']')) {
            return null;
        }
        return parsePort(host.substring(portSeparator + 1));
    }

    /**
     * Parse an {@code X-Forwarded-Port} value. Returns {@code null} when the
     * value is missing or is not a valid port number.
     */
    public static Integer parsePort(String rawPort) {
        String port = firstValue(rawPort);
        if (port == null) {
            return null;
        }
        try {
            int value = Integer.parseInt(port);
            return (value > 0 && value <= 65535) ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * The default port of a scheme.
     */
    public static int defaultPort(String scheme) {
        return "https".equalsIgnoreCase(scheme) || "wss".equalsIgnoreCase(scheme) ? 443 : 80;
    }

    /**
     * Prepend the forwarded prefix to a path — unless the path already
     * carries it, because a proxy may or may not have stripped the prefix
     * before forwarding the request.
     */
    public static String applyPrefix(String path, String prefix) {
        if (path == null) {
            return null;
        }
        if (prefix == null || prefix.isEmpty()) {
            return path;
        }
        if (path.equals(prefix) || path.startsWith(prefix + "/")) {
            return path;
        }
        return prefix + path;
    }

    /**
     * Compose {@code scheme://host[:port]}, leaving the port out when it is
     * the default of the scheme.
     */
    public static String baseUrl(String scheme, String host, Integer port) {
        StringBuilder url = new StringBuilder();
        url.append(scheme).append("://").append(host);
        if (port != null && port > 0 && port != defaultPort(scheme)) {
            url.append(':').append(port);
        }
        return url.toString();
    }

    /**
     * The first value of a possibly comma separated header.
     */
    private static String firstValue(String rawValue) {
        if (rawValue == null) {
            return null;
        }
        String value = rawValue.trim();
        int comma = value.indexOf(',');
        if (comma >= 0) {
            value = value.substring(0, comma).trim();
        }
        return value.isEmpty() ? null : value;
    }
}
