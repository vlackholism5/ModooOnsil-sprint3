package kr.swdl.modooonsil.environment.controller;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.constraints.Positive;
import kr.swdl.modooonsil.environment.domain.EnvironmentHistory;
import kr.swdl.modooonsil.environment.service.EnvironmentHistoryService;
import kr.swdl.modooonsil.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

/**
 * 온실 환경변화 최신값 및 기간별 이력 조회 REST 컨트롤러.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/cultivation-plans/{planId}/environment-history")
@Validated
public class EnvironmentHistoryRestController {

    private final EnvironmentHistoryService environmentHistoryService;

    @GetMapping
    public ResponseEntity<List<EnvironmentHistory>> findEnvironmentsByPlanId(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable @Positive Long planId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        Long memberId = requireMemberId(userDetails);
        return ResponseEntity.ok(environmentHistoryService.findEnvironmentsByPlanId(memberId,
                planId, startDate, endDate));
    }

    @GetMapping("/latest")
    public ResponseEntity<EnvironmentHistory> findCurrentEnvironmentByPlanId(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable @Positive Long planId) {
        Long memberId = requireMemberId(userDetails);
        return ResponseEntity
                .ok(environmentHistoryService.findCurrentEnvironmentByPlanId(memberId, planId));
    }

    private Long requireMemberId(CustomUserDetails userDetails) {
        if (userDetails == null || userDetails.getMemberId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인 정보가 없습니다.");
        }
        return userDetails.getMemberId();
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> handleStatus(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).body(exception.getBody());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(
            ConstraintViolationException exception) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                exception.getMessage());
        return ResponseEntity.badRequest().body(detail);
    }
}
