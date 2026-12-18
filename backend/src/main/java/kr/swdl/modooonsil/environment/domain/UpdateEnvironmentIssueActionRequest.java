package kr.swdl.modooonsil.environment.domain;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 온실 환경 이슈 조치 상태 및 조치 내용 변경 요청 DTO.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateEnvironmentIssueActionRequest {
    @NotBlank(message = "조치 상태를 선택하세요.")
    private String issueStatus;
    private String actionContent;
}
