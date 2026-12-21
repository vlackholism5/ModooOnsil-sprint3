package kr.swdl.modooonsil.security;

import kr.swdl.modooonsil.member.repository.MemberRepository;
import kr.swdl.modooonsil.security.jwt.JwtAuthorizationFilter;
import kr.swdl.modooonsil.security.jwt.JwtBasicAuthenticationFilter;
import kr.swdl.modooonsil.security.jwt.JwtProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.web.filter.CorsFilter;

/** API 보안 설정. 로그인 상태는 세션이 아니라 요청마다 보내는 JWT로 확인한다. */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration)
            throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
            AuthenticationManager authenticationManager, MemberRepository memberRepository,
            CorsFilter corsFilter, JwtProperties jwtProperties,
            @Value("${app.local-api-docs:false}") boolean localApiDocs) throws Exception {
        return http
                // 쿠키로 인증하지 않고 Authorization 헤더를 쓰므로 CSRF 보호를 끈다.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilter(corsFilter)
                // 로그인 처리(토큰 발급)
                .addFilter(new JwtAuthorizationFilter(authenticationManager, jwtProperties))
                // 로그인 이후 요청의 토큰 검증
                .addFilter(new JwtBasicAuthenticationFilter(authenticationManager, memberRepository,
                        jwtProperties))
                .authorizeHttpRequests(auth -> {
                    if (localApiDocs) {
                        auth.requestMatchers("/v3/api-docs/**", "/swagger-ui/**",
                                "/swagger-ui.html").permitAll();
                    }
                    auth.requestMatchers(HttpMethod.GET, "/api/members/availability").permitAll()
                            .requestMatchers(HttpMethod.POST, "/api/members").permitAll()
                            // 오류 응답(JSON)이 401로 가려지지 않게 한다.
                            .requestMatchers("/error").permitAll().anyRequest().authenticated();
                })
                // 로그인하지 않은 요청은 로그인 화면으로 보내지 않고 401만 돌려준다.
                .exceptionHandling(errors -> errors.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                // 이 서버에는 화면이 없으므로 로그인 전 요청 주소를 저장해 두었다가 돌아가지 않는다.
                .requestCache(RequestCacheConfigurer::disable)
                .logout(logout -> logout.logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler()))
                .build();
    }
}
