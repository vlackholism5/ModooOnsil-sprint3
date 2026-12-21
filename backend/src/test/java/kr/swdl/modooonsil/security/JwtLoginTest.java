package kr.swdl.modooonsil.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import kr.swdl.modooonsil.member.dto.MemberRegistrationRequest;
import kr.swdl.modooonsil.member.service.MemberService;
import kr.swdl.modooonsil.security.jwt.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class JwtLoginTest {
    private static final String PASSWORD = "current-password";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MemberService memberService;

    @Autowired
    private JwtProperties jwtProperties;

    private String username;

    @BeforeEach
    void setUp() {
        username = "grower" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        MemberRegistrationRequest registration = new MemberRegistrationRequest();
        registration.setUsername(username);
        registration.setPassword(PASSWORD);
        registration.setFarmName("장미 농장");
        registration.setDisplayName("김농부");
        memberService.register(registration);
    }

    @Test
    void 로그인하면_받은_토큰으로_내_정보를_조회한다() throws Exception {
        String token = login(PASSWORD).andExpect(status().isOk()).andReturn().getResponse()
                .getHeader(jwtProperties.headerName());

        assertThat(token).startsWith(jwtProperties.bearerPrefix());
        mockMvc.perform(get("/api/auth/me").header(jwtProperties.headerName(), token))
                .andExpect(status().isOk());
    }

    @Test
    void 온실_목록은_로그인_토큰이_있을_때만_조회한다() throws Exception {
        mockMvc.perform(get("/api/greenhouses/page")).andExpect(status().isUnauthorized());
        String token = login(PASSWORD).andExpect(status().isOk()).andReturn().getResponse()
                .getHeader(jwtProperties.headerName());
        mockMvc.perform(get("/api/greenhouses/page").header(jwtProperties.headerName(), token))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.items").isArray())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.total").value(0));
    }

    @Test
    void 비밀번호가_틀리면_토큰_없이_401() throws Exception {
        login("wrong-password").andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(jwtProperties.headerName()));
    }

    @Test
    void 로그인_본문이_JSON이_아니면_401() throws Exception {
        mockMvc.perform(post("/api/auth/login").content("username=a&password=b"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 토큰이_없거나_잘못되거나_만료되면_401() throws Exception {
        String expired = token(username, new Date(System.currentTimeMillis() - 1000));

        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        expectUnauthorized("invalid");
        expectUnauthorized(expired);
    }

    @Test
    void 존재하지_않는_회원의_토큰이면_401() throws Exception {
        expectUnauthorized(
                token("missing" + username, new Date(System.currentTimeMillis() + 60_000)));
    }

    private ResultActions login(String password) throws Exception {
        return mockMvc
                .perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(
                        "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)));
    }

    private void expectUnauthorized(String token) throws Exception {
        mockMvc.perform(get("/api/auth/me").header(jwtProperties.headerName(),
                jwtProperties.bearerPrefix() + token)).andExpect(status().isUnauthorized());
    }

    private String token(String username, Date expiresAt) {
        return JWT.create().withClaim("username", username).withExpiresAt(expiresAt)
                .sign(Algorithm.HMAC512(jwtProperties.secretKey()));
    }
}
