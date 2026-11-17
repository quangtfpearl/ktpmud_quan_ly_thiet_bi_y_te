package vn.edu.qltbyt.config;

import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import vn.edu.qltbyt.common.ApiErrors.ErrorBody;
import vn.edu.qltbyt.identity.AuthService;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }
    @Bean SecretKey jwtKey(@Value("${app.jwt-secret}") String secret) {
        byte[] key=secret.getBytes(StandardCharsets.UTF_8);
        if (key.length<32) throw new IllegalStateException("JWT_SECRET must contain at least 32 bytes");
        return new SecretKeySpec(key,"HmacSHA256");
    }
    @Bean JwtEncoder jwtEncoder(SecretKey key) { return new NimbusJwtEncoder(new ImmutableSecret<>(key)); }
    @Bean JwtDecoder jwtDecoder(SecretKey key) {
        var decoder=NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer("qltbyt-backend")); return decoder;
    }
    @Bean CorsConfigurationSource corsConfigurationSource(@Value("${app.allowed-origins}") String origins) {
        var config=new CorsConfiguration(); config.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        config.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization","Content-Type")); config.setAllowCredentials(false);
        var source=new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/**",config); return source;
    }
    @Bean SecurityFilterChain security(HttpSecurity http,JwtDecoder decoder,AuthService auth,ObjectMapper json) throws Exception {
        // Tokens are sent explicitly in Authorization/JSON, never in ambient cookies. No cookie session.
        return http.csrf(csrf -> csrf.disable()).cors(cors -> {})
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(requests -> requests
                .requestMatchers(HttpMethod.OPTIONS,"/**").permitAll()
                // Only the built UI is public. Every business API still requires a valid session.
                .requestMatchers(HttpMethod.GET,"/","/index.html","/favicon.svg","/assets/**").permitAll()
                .requestMatchers("/api/v1/auth/login","/api/v1/auth/refresh","/actuator/health","/v3/api-docs/**","/v3/api-docs.yaml","/swagger-ui/**","/swagger-ui.html","/error").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(errors -> errors.authenticationEntryPoint((request,response,error) -> {
                response.setStatus(401); response.setContentType("application/json;charset=UTF-8");
                json.writeValue(response.getOutputStream(),new ErrorBody("UNAUTHORIZED","Vui lòng đăng nhập.",Map.of()));
            }))
            .addFilterBefore(new JwtAuthenticationFilter(decoder,auth,json),UsernamePasswordAuthenticationFilter.class).build();
    }
}
