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
public class FindAllCultivationPlanVO {
    private Long memberId;
    private Long planId;
    private String planName;
    private String greenhouseName;
    private String cropName;
    private String varietyName;
    private String planStatus;
    private LocalDateTime plannedStartDate;
    private LocalDateTime plannedEndDate;
    private LocalDateTime actualStartDate;
    private LocalDateTime actualEndDate;
}
