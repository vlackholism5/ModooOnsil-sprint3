package kr.swdl.modooonsil.environment.service;

import com.github.pagehelper.PageHelper;
import kr.swdl.modooonsil.common.dto.PageRequest;
import kr.swdl.modooonsil.common.dto.PageResponse;
import kr.swdl.modooonsil.environment.domain.EnvironmentIssue;
import kr.swdl.modooonsil.environment.repository.EnvironmentIssueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 온실 환경 이슈 조회 및 조치 상태 관리 서비스.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnvironmentIssueService {

    private static final Set<String> ALLOWED_STATUSES = Set.of("발생", "조치중", "조치 완료");

    private final EnvironmentIssueRepository environmentIssueRepository;

    /**
     * 로그인 회원의 전체 환경 이슈 목록을 최신순으로 조회한다.
     */
    public List<EnvironmentIssue> findAll(Long memberId, Long planId, String issueStatus) {
        return environmentIssueRepository.findAll(memberId, planId,
                normalizeStatusFilter(issueStatus));
    }

    /**
     * 로그인 회원의 환경 이슈 목록을 페이징하여 조회한다.
     */
    public PageResponse<EnvironmentIssue> findPage(Long memberId, Long planId, String issueStatus,
            PageRequest page) {
        String normalizedStatus = normalizeStatusFilter(issueStatus);
        return PageResponse
                .from(PageHelper.<EnvironmentIssue>startPage(page.getPage(), page.getSize())
                        .doSelectPageInfo(() -> environmentIssueRepository.findAll(memberId, planId,
                                normalizedStatus)));
    }

    /**
     * 로그인 회원 소유의 환경 이슈 단건을 조회한다.
     */
    public EnvironmentIssue findByMemberIdAndIssueId(Long memberId, Long issueId) {
        EnvironmentIssue issue = environmentIssueRepository.findByMemberIdAndIssueId(memberId,
                issueId);
        if (issue == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "환경 이슈를 찾을 수 없습니다.");
        }
        return issue;
    }

    /**
     * 환경 이슈의 조치 상태 및 조치 내용을 변경한다.
     */
    @Transactional
    public EnvironmentIssue updateAction(Long memberId, Long issueId, String issueStatus,
            String actionContent) {
        String normalizedStatus = issueStatus != null ? issueStatus.trim() : "";
        if (!ALLOWED_STATUSES.contains(normalizedStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "허용되지 않은 조치 상태입니다.");
        }

        findByMemberIdAndIssueId(memberId, issueId);

        String normalizedContent = actionContent != null ? actionContent.trim() : null;
        if (normalizedContent != null && normalizedContent.isEmpty()) {
            normalizedContent = null;
        }
        LocalDateTime completedAt = "조치 완료".equals(normalizedStatus) ? LocalDateTime.now() : null;

        environmentIssueRepository.updateAction(issueId, normalizedStatus, normalizedContent,
                completedAt);
        return findByMemberIdAndIssueId(memberId, issueId);
    }

    private String normalizeStatusFilter(String issueStatus) {
        if (issueStatus == null) {
            return null;
        }
        String trimmed = issueStatus.trim();
        return trimmed.isEmpty() || "all".equalsIgnoreCase(trimmed) ? null : trimmed;
    }
}
