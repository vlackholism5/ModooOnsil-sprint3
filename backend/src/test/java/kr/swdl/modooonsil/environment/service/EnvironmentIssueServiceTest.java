package kr.swdl.modooonsil.environment.service;

import kr.swdl.modooonsil.common.dto.PageRequest;
import kr.swdl.modooonsil.common.dto.PageResponse;
import kr.swdl.modooonsil.cultivation.plan.domain.vo.CultivationPlan;
import kr.swdl.modooonsil.cultivation.plan.repository.CultivationPlanRepository;
import kr.swdl.modooonsil.environment.domain.EnvironmentIssue;
import kr.swdl.modooonsil.greenhouse.domain.Greenhouse;
import kr.swdl.modooonsil.greenhouse.repository.GreenhouseRepository;
import kr.swdl.modooonsil.member.domain.Member;
import kr.swdl.modooonsil.member.repository.MemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class EnvironmentIssueServiceTest {

    @Autowired
    EnvironmentIssueService environmentIssueService;

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    GreenhouseRepository greenhouseRepository;

    @Autowired
    CultivationPlanRepository cultivationPlanRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private Long memberId;
    private Long otherMemberId;
    private Long planId;
    private Long issueId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Member member = Member.builder()
                .farmName("환경이슈 서비스 테스트농장")
                .representativeName("김이슈")
                .username("이슈서비스_" + suffix)
                .password("테스트비밀번호!")
                .email("이슈서비스_" + suffix + "@test.kr")
                .phoneNumber("010-0000-0000")
                .certificationStatus("미인증")
                .build();
        memberRepository.addMember(member);
        memberId = member.getMemberId();

        Member other = Member.builder()
                .farmName("환경이슈 서비스 타인농장")
                .representativeName("이타인")
                .username("이슈서비스타인_" + suffix)
                .password("테스트비밀번호!")
                .email("이슈서비스타인_" + suffix + "@test.kr")
                .phoneNumber("010-1111-1111")
                .certificationStatus("미인증")
                .build();
        memberRepository.addMember(other);
        otherMemberId = other.getMemberId();

        Greenhouse greenhouse = Greenhouse.builder()
                .memberId(memberId)
                .greenhouseName("환경이슈 서비스 1온실_" + suffix)
                .greenhouseType("단동")
                .coverType("비닐")
                .buildingCount(1)
                .build();
        greenhouseRepository.addGreenhouse(greenhouse);

        Long standardId = jdbcTemplate.queryForObject(
                "SELECT standard_id FROM crop_stage_standard ORDER BY standard_id LIMIT 1",
                Long.class);

        CultivationPlan plan = CultivationPlan.builder()
                .memberId(memberId)
                .greenhouseId(greenhouse.getGreenhouseId())
                .standardId(standardId)
                .planName("환경이슈 서비스 작기_" + suffix)
                .plannedStartDate(LocalDateTime.of(2026, 10, 1, 0, 0))
                .plannedEndDate(LocalDateTime.of(2026, 12, 31, 0, 0))
                .build();
        cultivationPlanRepository.addCultivationPlan(plan);
        planId = plan.getPlanId();

        jdbcTemplate.update(
                "INSERT INTO greenhouse_issue (plan_id, issue_type, issue_message, occurred_at, issue_status, issue_value) " +
                        "VALUES (?, '온도', '온도 하한 미만', '2026-10-03 08:00:00', '발생', 16.500)",
                planId);
        issueId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test
    void 환경이슈_페이징_조회에_성공한다() {
        PageResponse<EnvironmentIssue> page = environmentIssueService.findPage(memberId, planId, "all", new PageRequest(1, 10));

        assertThat(page.getTotal()).isEqualTo(1);
        assertThat(page.getItems()).hasSize(1);
        assertThat(page.getItems().get(0).getIssueId()).isEqualTo(issueId);
    }

    @Test
    void 타인의_환경이슈는_조회하거나_수정할_수_없다() {
        assertThatThrownBy(() -> environmentIssueService.findByMemberIdAndIssueId(otherMemberId, issueId))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> environmentIssueService.updateAction(otherMemberId, issueId, "조치중", "확인"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void 허용되지_않은_조치상태는_400_오류를_반환한다() {
        assertThatThrownBy(() -> environmentIssueService.updateAction(memberId, issueId, "대기", "확인"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void 조치_완료로_변경하면_완료일시가_기록된다() {
        EnvironmentIssue updated = environmentIssueService.updateAction(memberId, issueId, "조치 완료", "보온 커튼 가동");

        assertThat(updated.getIssueStatus()).isEqualTo("조치 완료");
        assertThat(updated.getActionContent()).isEqualTo("보온 커튼 가동");
        assertThat(updated.getActionCompletedAt()).isNotNull();
    }

    @Test
    void 조치_완료에서_조치중으로_변경하면_완료일시가_초기화된다() {
        environmentIssueService.updateAction(memberId, issueId, "조치 완료", "보온 커튼 가동");
        EnvironmentIssue reopened = environmentIssueService.updateAction(memberId, issueId, "조치중", "추가 온도 점검 중");

        assertThat(reopened.getIssueStatus()).isEqualTo("조치중");
        assertThat(reopened.getActionContent()).isEqualTo("추가 온도 점검 중");
        assertThat(reopened.getActionCompletedAt()).isNull();
    }
}
