package com.dyrnq.httpbin.component;

import jakarta.servlet.ServletContext;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;
import java.util.Enumeration;

@Component
public class ApplicationReadyListener implements ApplicationListener<ApplicationReadyEvent> {
    Logger logger = LoggerFactory.getLogger(ApplicationReadyListener.class);

    @Autowired
    ServletContext servletContext;
    @Autowired
    private Environment environment;
    @Autowired
    private String schema;

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        String serverPort = environment.getProperty("server.port");
        String serverAddress = environment.getProperty("server.address");
        String springMVCServletPath = environment.getProperty("spring.mvc.servlet.path");

        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();

            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterface = networkInterfaces.nextElement();
                boolean printed = false;

                for (InetAddress address : Collections.list(networkInterface.getInetAddresses())) {
                    if (!(address instanceof Inet4Address)) {
                        continue;
                    }

                    StringBuffer sb = new StringBuffer();
                    sb.append(schema);
                    sb.append("://");
                    sb.append(address.getHostAddress());
                    sb.append(StringUtils.equalsIgnoreCase("80", serverPort) ? "" : (":" + serverPort));
                    sb.append(servletContext.getContextPath());
                    if (springMVCServletPath != null && !"".equalsIgnoreCase(springMVCServletPath) && !"/".equalsIgnoreCase(springMVCServletPath)) {
                        sb.append(springMVCServletPath);
                        if (!springMVCServletPath.endsWith("/")) {
                            sb.append("/");
                        }
                    }
                    System.out.print(sb);
                    printed = true;
                }

                if (printed) {
                    System.out.println();
                }
            }
        } catch (SocketException e) {
            logger.warn("unable to enumerate the network interfaces: {}", e.getMessage());
        }
    }
}
