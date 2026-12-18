package kr.swdl.modooonsil.environment.repository;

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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class EnvironmentIssueRepositoryTest {

    @Autowired
    EnvironmentIssueRepository environmentIssueRepository;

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
    private Long firstIssueId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Member member = Member.builder()
                .farmName("환경이슈 테스트농장")
                .representativeName("김이슈")
                .username("이슈테스트_" + suffix)
                .password("테스트비밀번호!")
                .email("이슈테스트_" + suffix + "@test.kr")
                .phoneNumber("010-0000-0000")
                .certificationStatus("미인증")
                .build();
        memberRepository.addMember(member);
        memberId = member.getMemberId();

        Member other = Member.builder()
                .farmName("환경이슈 타인농장")
                .representativeName("이타인")
                .username("이슈타인_" + suffix)
                .password("테스트비밀번호!")
                .email("이슈타인_" + suffix + "@test.kr")
                .phoneNumber("010-1111-1111")
                .certificationStatus("미인증")
                .build();
        memberRepository.addMember(other);
        otherMemberId = other.getMemberId();

        Greenhouse greenhouse = Greenhouse.builder()
                .memberId(memberId)
                .greenhouseName("환경이슈 1온실_" + suffix)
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
                .planName("환경이슈 테스트 작기_" + suffix)
                .plannedStartDate(LocalDateTime.of(2026, 10, 1, 0, 0))
                .plannedEndDate(LocalDateTime.of(2026, 12, 31, 0, 0))
                .build();
        cultivationPlanRepository.addCultivationPlan(plan);
        planId = plan.getPlanId();

        jdbcTemplate.update(
                "INSERT INTO greenhouse_issue (plan_id, issue_type, issue_message, occurred_at, issue_status, issue_value) " +
                        "VALUES (?, '온도', '온도 하한 미만', '2026-10-03 08:00:00', '발생', 15.200)",
                planId);
        firstIssueId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        jdbcTemplate.update(
                "INSERT INTO greenhouse_issue (plan_id, issue_type, issue_message, occurred_at, issue_status, issue_value, action_content) " +
                        "VALUES (?, '습도', '습도 상한 초과', '2026-10-04 09:00:00', '조치중', 88.500, '환기팬 가동 중')",
                planId);
    }

    @Test
    void 회원의_환경이슈_목록을_최신순으로_조회한다() {
        List<EnvironmentIssue> issues = environmentIssueRepository.findAll(memberId, null, null);

        assertThat(issues).hasSize(2);
        assertThat(issues.get(0).getIssueType()).isEqualTo("습도");
        assertThat(issues.get(1).getIssueType()).isEqualTo("온도");
    }

    @Test
    void 조치상태와_작기계획으로_필터링하고_타인_데이터는_조회되지_않는다() {
        assertThat(environmentIssueRepository.findAll(memberId, planId, "발생")).hasSize(1);
        assertThat(environmentIssueRepository.findAll(otherMemberId, null, null)).isEmpty();
        assertThat(environmentIssueRepository.findByMemberIdAndIssueId(otherMemberId, firstIssueId)).isNull();
    }

    @Test
    void 조치상태와_조치내용을_수정한다() {
        LocalDateTime completedAt = LocalDateTime.of(2026, 10, 3, 10, 0);
        int updated = environmentIssueRepository.updateAction(firstIssueId, "조치 완료", "난방기 가동 완료", completedAt);

        assertThat(updated).isEqualTo(1);
        EnvironmentIssue found = environmentIssueRepository.findByMemberIdAndIssueId(memberId, firstIssueId);
        assertThat(found.getIssueStatus()).isEqualTo("조치 완료");
        assertThat(found.getActionContent()).isEqualTo("난방기 가동 완료");
        assertThat(found.getActionCompletedAt()).isEqualTo(completedAt);
    }
}
