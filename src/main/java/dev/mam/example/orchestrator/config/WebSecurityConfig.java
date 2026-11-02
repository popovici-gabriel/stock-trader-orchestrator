package dev.mam.example.orchestrator.config;

import org.springframework.boot.actuate.info.InfoEndpoint;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.boot.micrometer.metrics.autoconfigure.export.prometheus.PrometheusScrapeEndpoint;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

import com.unitedinternet.mam.hammer.mamconfiguration.security.web.MaMEndpoints;

import jakarta.servlet.DispatcherType;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication
public class WebSecurityConfig {

    /**
     * Application specific security filter chain. By default:
     * <li>allows unauthenticated calls to known HTTP resources
     * <li>allows unauthenticated calls to liveness, readiness probe endpoints
     * <li>allows error page and security.txt endpoint
     * <li>denies access to all other paths
     * <li>enables CSRF. If app is stateless and clients do not send an XSRF-Token, then you should change it to disabled to prevent 403 for non-GET requests.
     *
     * @see <a href="https://mam-confluence.1and1.com/x/hrFjAQ#SpringBootRecommendations-Authorization">Best Practices</a>
     */
    @Bean
    @Order(1)
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        return http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/.well-known/security.txt").permitAll()
                        .requestMatchers("/").permitAll()
                        .requestMatchers("/mcp").permitAll()
                        .anyRequest().denyAll()
                )
                // MCP clients do not send CSRF tokens; the endpoint only serves read-only tools
                .csrf(csrf -> csrf.ignoringRequestMatchers("/mcp"))
                .build();
    }

    /**
     * Management endpoint specific security filter chain. By default:
     * <li>allows unauthenticated calls to non-sensitive actuator endpoints
     * <li>denies all other endpoints to prevent accidental exposure of sensitive endpoints
     */
    @Bean
    @Order(0)
    SecurityFilterChain managementSecurityFilterChain(HttpSecurity http) {
        return http
                .securityMatcher("/-system/**")
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(
                                EndpointRequest.to(
                                        InfoEndpoint.class,
                                        HealthEndpoint.class,
                                        PrometheusScrapeEndpoint.class
                                )
                        ).permitAll()
                        .requestMatchers(MaMEndpoints.unauthenticated()).permitAll()
                        .requestMatchers(EndpointRequest.toAnyEndpoint()).denyAll()
                )
                .build();
    }
}
