package kr.swdl.modooonsil.security.jwt;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kr.swdl.modooonsil.member.domain.Member;
import kr.swdl.modooonsil.member.repository.MemberRepository;
import kr.swdl.modooonsil.security.CustomUserDetails;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

import java.io.IOException;

/** 요청 헤더의 JWT를 검증해 로그인한 회원으로 등록한다. */
@Slf4j
public class JwtBasicAuthenticationFilter extends BasicAuthenticationFilter {
    private final MemberRepository memberRepository;
    private final JwtProperties jwtProperties;

    public JwtBasicAuthenticationFilter(AuthenticationManager authenticationManager,
                                        MemberRepository memberRepository, JwtProperties jwtProperties) {
        super(authenticationManager);
        this.memberRepository = memberRepository;
        this.jwtProperties = jwtProperties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String header = request.getHeader(jwtProperties.headerName());
        if (header != null && header.startsWith(jwtProperties.bearerPrefix())) {
            authenticate(request, header.substring(jwtProperties.bearerPrefix().length()));
        }
        chain.doFilter(request, response);
    }

    // 토큰이 유효하지 않으면 인증 없이 통과시킨다. 로그인이 필요한 주소는 뒤에서 401로 막힌다.
    private void authenticate(HttpServletRequest request, String token) {
        String username;
        try {
            username = JWT.require(Algorithm.HMAC512(jwtProperties.secretKey()))
                    .build().verify(token).getClaim("username").asString();
        } catch (TokenExpiredException e) {
            // 만료는 정상적으로 일어나는 일이라 경고로 남기지 않는다.
            log.info("JWT 만료: {} {}", request.getMethod(), request.getRequestURI());
            return;
        } catch (JWTVerificationException e) {
            // 예외 메시지에 토큰 내용이 섞일 수 있어 종류만 남긴다.
            log.warn("JWT 검증 실패: {} {} ({})", request.getMethod(), request.getRequestURI(),
                    e.getClass().getSimpleName());
            return;
        }

        // 토큰 발급 뒤 탈퇴한 회원을 막기 위해 매번 DB에서 확인한다.
        Member member = memberRepository.findActiveMemberByUsername(username);
        if (member == null) {
            log.warn("JWT의 회원을 찾을 수 없음: {} {}", request.getMethod(), request.getRequestURI());
            return;
        }
        CustomUserDetails userDetails = new CustomUserDetails(member);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities()));
        log.debug("JWT 인증 성공: memberId={}, {} {}", userDetails.getMemberId(),
                request.getMethod(), request.getRequestURI());
    }
}
