package kr.swdl.modooonsil.environment.controller;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import kr.swdl.modooonsil.common.dto.PageRequest;
import kr.swdl.modooonsil.common.dto.PageResponse;
import kr.swdl.modooonsil.environment.domain.EnvironmentIssue;
import kr.swdl.modooonsil.environment.domain.UpdateEnvironmentIssueActionRequest;
import kr.swdl.modooonsil.environment.service.EnvironmentIssueService;
import kr.swdl.modooonsil.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * 온실 환경 이슈 목록 조회 및 조치 상태 변경 REST 컨트롤러.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/environment-issues")
@Validated
public class EnvironmentIssueRestController {

    private final EnvironmentIssueService environmentIssueService;

    @GetMapping
    public ResponseEntity<List<EnvironmentIssue>> findAll(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) @Positive Long planId,
            @RequestParam(required = false) String issueStatus) {
        Long memberId = requireMemberId(userDetails);
        return ResponseEntity.ok(environmentIssueService.findAll(memberId, planId, issueStatus));
    }

    @GetMapping("/page")
    public ResponseEntity<PageResponse<EnvironmentIssue>> findPage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) @Positive Long planId,
            @RequestParam(required = false) String issueStatus,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long memberId = requireMemberId(userDetails);
        return ResponseEntity.ok(environmentIssueService.findPage(memberId, planId, issueStatus,
                new PageRequest(page, size)));
    }

    @GetMapping("/{issueId}")
    public ResponseEntity<EnvironmentIssue> findById(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable @Positive Long issueId) {
        Long memberId = requireMemberId(userDetails);
        return ResponseEntity
                .ok(environmentIssueService.findByMemberIdAndIssueId(memberId, issueId));
    }

    @RequestMapping(value = "/{issueId}", method = {RequestMethod.PATCH, RequestMethod.PUT})
    public ResponseEntity<EnvironmentIssue> updateAction(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable @Positive Long issueId,
            @Valid @RequestBody UpdateEnvironmentIssueActionRequest request) {
        Long memberId = requireMemberId(userDetails);
        return ResponseEntity.ok(environmentIssueService.updateAction(memberId, issueId,
                request.getIssueStatus(), request.getActionContent()));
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
        return ResponseEntity.badRequest().body(
                ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(
            MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream().findFirst()
                .map(error -> error.getDefaultMessage()).orElse("요청 값이 올바르지 않습니다.");
        return ResponseEntity.badRequest()
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message));
    }
}
