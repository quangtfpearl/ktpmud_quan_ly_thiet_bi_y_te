package vn.edu.qltbyt.config;

import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WebServerConfig {
    @Bean WebServerFactoryCustomizer<TomcatServletWebServerFactory> nio2Connector() {
        // NIO2 uses IOCP on Windows; avoids the selector loopback-pipe failure on this development host.
        return factory -> factory.setProtocol("org.apache.coyote.http11.Http11Nio2Protocol");
    }
}
