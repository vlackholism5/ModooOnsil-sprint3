package kr.swdl.modooonsil.cultivation.plan.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

@Getter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCultivationPlan {
    private Long memberId;
    private Long planId;
    private Long greenhouseId;
    private Long standardId;
    private String planName;
    private LocalDateTime plannedStartDate;
    private LocalDateTime plannedEndDate;
    private LocalDateTime updatedAt;
}
