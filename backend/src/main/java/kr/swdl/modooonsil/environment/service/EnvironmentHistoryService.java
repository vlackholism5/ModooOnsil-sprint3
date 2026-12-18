package kr.swdl.modooonsil.environment.service;

import kr.swdl.modooonsil.cultivation.plan.service.CultivationPlanService;
import kr.swdl.modooonsil.environment.domain.EnvironmentHistory;
import kr.swdl.modooonsil.environment.repository.EnvironmentHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 온실 환경변화(최신 측정값 및 기간별 이력) 조회 서비스.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnvironmentHistoryService {

    private final CultivationPlanService cultivationPlanService;
    private final EnvironmentHistoryRepository environmentHistoryRepository;

    /**
     * 로그인 회원 소유의 작기에 대한 최신 환경 측정값 1건을 조회한다.
     */
    public EnvironmentHistory findCurrentEnvironmentByPlanId(Long memberId, Long planId) {
        cultivationPlanService.findByMemberIdAndPlanId(memberId, planId);
        return environmentHistoryRepository.findCurrentEnvironmentByPlanId(planId);
    }

    /**
     * 로그인 회원 소유의 작기에 대한 기간별 환경 측정 이력을 조회한다.
     */
    public List<EnvironmentHistory> findEnvironmentsByPlanId(
            Long memberId,
            Long planId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        cultivationPlanService.findByMemberIdAndPlanId(memberId, planId);
        validateDateRange(startDate, endDate);

        LocalDateTime startDateTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = endDate != null ? endDate.atStartOfDay() : null;

        return environmentHistoryRepository.findEnvironmentsByPlanId(planId, startDateTime, endDateTime);
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "조회 종료일은 시작일보다 빠를 수 없습니다.");
        }
    }
}
