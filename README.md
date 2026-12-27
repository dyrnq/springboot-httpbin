# springboot-httpbin

A java(springboot) port of the venerable [httpbin.org](httpbin.org) HTTP request & response testing service.

Inspired by [httpbin](https://httpbin.org/) [go-httpbin](https://github.com/mccutchen/go-httpbin) and [java-httpbin](https://github.com/gaul/java-httpbin).

Special thanks [fastapi-httpbin](https://github.com/dmuth/fastapi-httpbin) and [openapi-generator](https://github.com/OpenAPITools/openapi-generator).

## usage

```bash
docker run -p 8080:8080 dyrnq/springboot-httpbin
```

| env                                    | jvm options                            | application args                       |
|----------------------------------------|----------------------------------------|----------------------------------------|
| SERVER_SERVLET_CONTEXT_PATH            | -Dserver.servlet.context-path          | --server.servlet.context-path          |
| SPRING_MVC_SERVLET_PATH                | -Dspring.mvc.servlet.path              | --spring.mvc.servlet.path              |
| OPENAPI_SPRINGBOOT_HTTPBIN_BASE_PATH   | -Dopenapi.springboot-httpbin.base-path | --openapi.springboot-httpbin.base-path |
| HTTPBIN_PROXY_HEADERS_ENABLED          | -Dhttpbin.proxy-headers.enabled        | --httpbin.proxy-headers.enabled        |
| JAVA_OPTS                              |                                        |                                        |
| JAR  tomcat, jetty, undertow, reactive |                                        |                                        |

e.g.

```bash
docker run -p 8080:8080 -e JAR=undertow -e JAVA_OPTS='-Xms1g -Xmx1g' dyrnq/springboot-httpbin
```

### behind a reverse proxy

When the application runs behind a reverse proxy, the proxy usually rewrites
the request: it terminates the TLS connection, may serve the application
under a path prefix and forwards the request to a different port. The
`X-Forwarded-*` headers describe what the client actually asked for.

Set `httpbin.proxy-headers.enabled=true` to let the application use them when
it rebuilds the externally visible URL — the `url` field of `/get`,
`/anything`, `/json`, … and the `Location` header of the redirect endpoints:

| header                | effect                                                    |
|-----------------------|-----------------------------------------------------------|
| `X-Forwarded-Proto`   | the scheme the client used (`https`)                     |
| `X-Forwarded-Host`    | the host the client addressed                            |
| `X-Forwarded-Port`    | the port the client addressed                            |
| `X-Forwarded-Prefix`  | the path prefix the proxy stripped off the request        |

```bash
curl -H 'X-Forwarded-Proto: https' \
     -H 'X-Forwarded-Host: httpbin.example.com' \
     -H 'X-Forwarded-Prefix: /api' \
     http://127.0.0.1:8080/get
# {"url": "https://httpbin.example.com/api/get", ...}
```

The headers stay visible in `/headers` either way — an httpbin has to show
what the client sent.

> **Only enable this behind a proxy that overwrites these headers.** A client
> could otherwise pretend to be any host, which would turn the redirect
> endpoints into an open redirect. The setting is off by default.

options use precompile jar

```bash
curl -O -fSL -# https://github.com/dyrnq/springboot-httpbin/releases/download/v0.0.1/springboot-httpbin-tomcat.jar
java -jar springboot-httpbin-tomcat.jar
```

also see [spring-boot/appendix/application-properties](https://docs.spring.io/spring-boot/appendix/application-properties/index.html)

## original httpbin openapi

- [https://httpbin.org/spec.json](https://httpbin.org/spec.json)
- [https://httpbin.dmuth.org/openapi.json](https://httpbin.dmuth.org/openapi.json)
- [httpbin.yaml on GitHub](https://github.com/Kong/swagger-ui-kong-theme/blob/main/demo/public/specs/httpbin.yaml)

See also

| website                                | source                                                              | docker                                   |
|----------------------------------------|---------------------------------------------------------------------|------------------------------------------|
| [httpbin.org](https://httpbin.org)     | [postmanlabs/httpbin](https://github.com/postmanlabs/httpbin)       | docker run -p 80:80 kennethreitz/httpbin |
| [httpbin.rs](https://httpbin.rs)       | [duskmoon314/httpbin-rs](https://github.com/duskmoon314/httpbin-rs) |                                          |
| [httpbingo.org](https://httpbingo.org) | [mccutchen/go-httpbin](https://github.com/mccutchen/go-httpbin)     | docker run -P mccutchen/go-httpbin       |
|                                        | [gaul/java-httpbin](https://github.com/gaul/java-httpbin)           |                                          |
|                                        | [SakigamiYang/httpbin4j](https://github.com/SakigamiYang/httpbin4j) |                                          |

## ref

- <https://github.com/OpenAPITools/openapi-generator/blob/master/docs/generators/spring.md>
