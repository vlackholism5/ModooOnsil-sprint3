package kr.swdl.modooonsil.environment.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 온실 환경 이슈 도메인 모델.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnvironmentIssue {
    private Long issueId;
    private Long planId;
    private String issueType;
    private String issueMessage;
    private LocalDateTime occurredAt;
    private String issueStatus;
    private BigDecimal issueValue;
    private String actionContent;
    private LocalDateTime actionCompletedAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    // 조회용 조인 필드
    private String planName;
    private Long greenhouseId;
    private String greenhouseName;
    private String cropName;
    private String varietyName;
}
