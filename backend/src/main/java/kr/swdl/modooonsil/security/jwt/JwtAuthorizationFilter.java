package kr.swdl.modooonsil.security.jwt;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kr.swdl.modooonsil.member.domain.Member;
import kr.swdl.modooonsil.security.CustomUserDetails;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Date;
import java.util.Map;

/** 로그인 요청(JSON)을 인증하고, 성공하면 응답 헤더에 JWT를 담아 준다. */
@Slf4j
public class JwtAuthorizationFilter extends UsernamePasswordAuthenticationFilter {
    private static final String LOGIN_URL = "/api/auth/login";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JwtProperties jwtProperties;

    public JwtAuthorizationFilter(AuthenticationManager authenticationManager, JwtProperties jwtProperties) {
        super(authenticationManager);
        this.jwtProperties = jwtProperties;
        // 지정하지 않으면 기본 주소인 /login만 처리한다.
        setFilterProcessesUrl(LOGIN_URL);
    }

    @Override
    public Authentication attemptAuthentication(HttpServletRequest request, HttpServletResponse response)
            throws AuthenticationException {
        try {
            Member member = objectMapper.readValue(request.getInputStream(), Member.class);
            return getAuthenticationManager().authenticate(
                    new UsernamePasswordAuthenticationToken(member.getUsername(), member.getPassword()));
        } catch (IOException | JacksonException e) {
            throw new AuthenticationServiceException("로그인 요청 본문을 읽을 수 없습니다.", e);
        }
    }

    @Override
    protected void successfulAuthentication(HttpServletRequest request, HttpServletResponse response,
                                            FilterChain chain, Authentication authResult) throws IOException {
        CustomUserDetails userDetails = (CustomUserDetails) authResult.getPrincipal();
        String token = JWT.create()
                .withSubject(userDetails.getUsername())
                .withExpiresAt(new Date(System.currentTimeMillis() + jwtProperties.expirationMs()))
                .withClaim("id", userDetails.getMemberId())
                .withClaim("username", userDetails.getUsername())
                .sign(Algorithm.HMAC512(jwtProperties.secretKey()));

        response.addHeader(jwtProperties.headerName(), jwtProperties.bearerPrefix() + token);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(Map.of("message", "loginOK")));
        log.info("로그인 성공: memberId={}", userDetails.getMemberId());
    }

    @Override
    protected void unsuccessfulAuthentication(HttpServletRequest request, HttpServletResponse response,
                                              AuthenticationException failed) throws IOException, ServletException {
        // 입력값(아이디·비밀번호)은 남기지 않고 실패 종류만 남긴다.
        log.warn("로그인 실패: {}", failed.getClass().getSimpleName());
        super.unsuccessfulAuthentication(request, response, failed);
    }
}
