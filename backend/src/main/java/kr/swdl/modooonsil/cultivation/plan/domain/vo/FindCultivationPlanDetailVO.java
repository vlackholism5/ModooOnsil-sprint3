package kr.swdl.modooonsil.cultivation.plan.domain.vo;

import kr.swdl.modooonsil.common.BaseEntity;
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
public class FindCultivationPlanDetailVO extends BaseEntity {
    private Long planId;
    private Long greenhouseId;
    private Long cropId;
    private Long standardId;
    private String planName;
    private String greenhouseName;
    private String cropName;
    private String varietyName;
    private LocalDateTime plannedStartDate;
    private LocalDateTime plannedEndDate;
    private LocalDateTime actualStartDate;
    private LocalDateTime actualEndDate;
    private String planStatus;
    private String endReason;
}
