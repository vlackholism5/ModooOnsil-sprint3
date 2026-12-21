package kr.swdl.modooonsil.security.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** JWT 설정. 값은 .env의 JWT_* 항목에서 읽는다. */
@ConfigurationProperties("jwt")
public record JwtProperties(String secretKey, long expirationMs, String tokenPrefix,
        String headerName) {

    /** 토큰 앞에 붙는 값. .env에서는 끝 공백이 지워지기 쉬워 여기서 공백을 붙인다. */
    public String bearerPrefix() {
        return tokenPrefix + " ";
    }

    /** 로그 등에 비밀키가 찍히지 않게 한다. */
    @Override
    public String toString() {
        return "JwtProperties[secretKey=***, expirationMs=" + expirationMs + "]";
    }
}
