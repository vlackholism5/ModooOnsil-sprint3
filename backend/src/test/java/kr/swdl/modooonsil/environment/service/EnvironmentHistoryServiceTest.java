package kr.swdl.modooonsil.environment.service;

import kr.swdl.modooonsil.cultivation.plan.domain.vo.CultivationPlan;
import kr.swdl.modooonsil.cultivation.plan.repository.CultivationPlanRepository;
import kr.swdl.modooonsil.environment.domain.EnvironmentHistory;
import kr.swdl.modooonsil.environment.repository.EnvironmentHistoryRepository;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class EnvironmentHistoryServiceTest {

    @Autowired
    EnvironmentHistoryService environmentHistoryService;

    @Autowired
    EnvironmentHistoryRepository environmentHistoryRepository;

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
    private Long emptyPlanId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Member member = Member.builder()
                .farmName("환경이력 서비스 테스트농장")
                .representativeName("김환경")
                .username("환경서비스_" + suffix)
                .password("테스트비밀번호!")
                .email("환경서비스_" + suffix + "@test.kr")
                .phoneNumber("010-0000-0000")
                .certificationStatus("미인증")
                .build();
        memberRepository.addMember(member);
        memberId = member.getMemberId();

        Member otherMember = Member.builder()
                .farmName("환경이력 타인농장")
                .representativeName("이타인")
                .username("환경타인_" + suffix)
                .password("테스트비밀번호!")
                .email("환경타인_" + suffix + "@test.kr")
                .phoneNumber("010-1111-1111")
                .certificationStatus("미인증")
                .build();
        memberRepository.addMember(otherMember);
        otherMemberId = otherMember.getMemberId();

        Greenhouse greenhouse = Greenhouse.builder()
                .memberId(memberId)
                .greenhouseName("환경이력 서비스 1온실_" + suffix)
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
                .planName("환경이력 서비스 테스트 작기_" + suffix)
                .plannedStartDate(LocalDateTime.of(2026, 10, 1, 0, 0))
                .plannedEndDate(LocalDateTime.of(2026, 12, 31, 0, 0))
                .build();
        cultivationPlanRepository.addCultivationPlan(plan);
        planId = plan.getPlanId();

        CultivationPlan emptyPlan = CultivationPlan.builder()
                .memberId(memberId)
                .greenhouseId(greenhouse.getGreenhouseId())
                .standardId(standardId)
                .planName("환경이력 서비스 빈 작기_" + suffix)
                .plannedStartDate(LocalDateTime.of(2026, 10, 1, 0, 0))
                .plannedEndDate(LocalDateTime.of(2026, 12, 31, 0, 0))
                .build();
        cultivationPlanRepository.addCultivationPlan(emptyPlan);
        emptyPlanId = emptyPlan.getPlanId();

        environmentHistoryRepository.addEnvironmentHistory(EnvironmentHistory.builder()
                .planId(planId)
                .measuredAt(LocalDateTime.of(2026, 10, 5, 10, 0))
                .temperature(21.5)
                .humidity(68.0)
                .co2(620.0)
                .build());

        environmentHistoryRepository.addEnvironmentHistory(EnvironmentHistory.builder()
                .planId(planId)
                .measuredAt(LocalDateTime.of(2026, 10, 7, 15, 0))
                .temperature(23.4)
                .humidity(64.0)
                .co2(650.0)
                .build());
    }

    @Test
    void 본인_작기_최신_및_기간_이력_정상_조회() {
        LocalDate start = LocalDate.of(2026, 10, 1);
        LocalDate end = LocalDate.of(2026, 10, 7);

        EnvironmentHistory current = environmentHistoryService.findCurrentEnvironmentByPlanId(memberId, planId);
        List<EnvironmentHistory> histories = environmentHistoryService.findEnvironmentsByPlanId(memberId, planId, start, end);

        assertThat(current).isNotNull();
        assertThat(current.getMeasuredAt()).isEqualTo(LocalDateTime.of(2026, 10, 7, 15, 0));
        assertThat(current.getTemperature()).isEqualTo(23.4);

        assertThat(histories).hasSize(2);
        assertThat(histories.get(0).getMeasuredAt()).isEqualTo(LocalDateTime.of(2026, 10, 7, 15, 0));
        assertThat(histories.get(1).getMeasuredAt()).isEqualTo(LocalDateTime.of(2026, 10, 5, 10, 0));
    }

    @Test
    void 다른_회원_작기_접근_제한() {
        assertThatThrownBy(() -> environmentHistoryService.findCurrentEnvironmentByPlanId(otherMemberId, planId))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> environmentHistoryService.findEnvironmentsByPlanId(
                otherMemberId, planId, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 7)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void 본인_작기_이력_0건_조회() {
        EnvironmentHistory current = environmentHistoryService.findCurrentEnvironmentByPlanId(memberId, emptyPlanId);
        List<EnvironmentHistory> histories = environmentHistoryService.findEnvironmentsByPlanId(
                memberId, emptyPlanId, null, null);

        assertThat(current).isNull();
        assertThat(histories).isEmpty();
    }

    @Test
    void 시작일이_종료일보다_늦으면_400_예외() {
        LocalDate start = LocalDate.of(2026, 10, 10);
        LocalDate end = LocalDate.of(2026, 10, 1);

        assertThatThrownBy(() -> environmentHistoryService.findEnvironmentsByPlanId(memberId, planId, start, end))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST));
    }
}
