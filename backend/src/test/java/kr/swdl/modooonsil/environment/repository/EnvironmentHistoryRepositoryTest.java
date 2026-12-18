package kr.swdl.modooonsil.environment.repository;

import kr.swdl.modooonsil.cultivation.plan.domain.vo.CultivationPlan;
import kr.swdl.modooonsil.cultivation.plan.repository.CultivationPlanRepository;
import kr.swdl.modooonsil.environment.domain.EnvironmentHistory;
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
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class EnvironmentHistoryRepositoryTest {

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

    private Long testPlanId;
    private Long emptyPlanId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Member member = Member.builder()
                .farmName("환경이력 테스트농장")
                .representativeName("김환경")
                .username("환경이력테스트_" + suffix)
                .password("테스트비밀번호!")
                .email("환경이력_" + suffix + "@test.kr")
                .phoneNumber("010-0000-0000")
                .certificationStatus("미인증")
                .build();
        memberRepository.addMember(member);

        Greenhouse greenhouse = Greenhouse.builder()
                .memberId(member.getMemberId())
                .greenhouseName("환경이력 테스트 1온실_" + suffix)
                .greenhouseType("단동")
                .coverType("비닐")
                .buildingCount(1)
                .build();
        greenhouseRepository.addGreenhouse(greenhouse);

        Long standardId = jdbcTemplate.queryForObject(
                "SELECT standard_id FROM crop_stage_standard ORDER BY standard_id LIMIT 1",
                Long.class);

        CultivationPlan plan = CultivationPlan.builder()
                .memberId(member.getMemberId())
                .greenhouseId(greenhouse.getGreenhouseId())
                .standardId(standardId)
                .planName("환경이력 조회 테스트 작기_" + suffix)
                .plannedStartDate(LocalDateTime.of(2026, 10, 1, 0, 0))
                .plannedEndDate(LocalDateTime.of(2026, 12, 31, 0, 0))
                .build();
        cultivationPlanRepository.addCultivationPlan(plan);
        testPlanId = plan.getPlanId();

        CultivationPlan emptyPlan = CultivationPlan.builder()
                .memberId(member.getMemberId())
                .greenhouseId(greenhouse.getGreenhouseId())
                .standardId(standardId)
                .planName("환경이력 미측정 빈 작기_" + suffix)
                .plannedStartDate(LocalDateTime.of(2026, 10, 1, 0, 0))
                .plannedEndDate(LocalDateTime.of(2026, 12, 31, 0, 0))
                .build();
        cultivationPlanRepository.addCultivationPlan(emptyPlan);
        emptyPlanId = emptyPlan.getPlanId();

        environmentHistoryRepository.addEnvironmentHistory(EnvironmentHistory.builder()
                .planId(testPlanId)
                .measuredAt(LocalDateTime.of(2026, 10, 1, 9, 0))
                .temperature(22.1)
                .humidity(64.0)
                .co2(420.0)
                .radiation(250.0)
                .light(9000.0)
                .soilTemperature(20.5)
                .soilMoisture(32.0)
                .soilEc(1.5)
                .soilPh(6.3)
                .build());
        environmentHistoryRepository.addEnvironmentHistory(EnvironmentHistory.builder()
                .planId(testPlanId)
                .measuredAt(LocalDateTime.of(2026, 10, 3, 14, 0))
                .temperature(24.3)
                .humidity(61.5)
                .co2(440.0)
                .radiation(310.0)
                .light(11500.0)
                .soilTemperature(21.8)
                .soilMoisture(34.0)
                .soilEc(1.6)
                .soilPh(6.4)
                .build());
    }

    @Test
    void 최신_환경_측정_정보_조회() {
        EnvironmentHistory environmentHistory = environmentHistoryRepository.findCurrentEnvironmentByPlanId(testPlanId);

        assertNotNull(environmentHistory);
        assertEquals(testPlanId, environmentHistory.getPlanId());
        assertEquals(LocalDateTime.of(2026, 10, 3, 14, 0), environmentHistory.getMeasuredAt());
    }

    @Test
    void 환경_측정_이력_조회() {
        List<EnvironmentHistory> environmentHistoryList = environmentHistoryRepository.findEnvironmentsByPlanId(testPlanId, null, null);

        assertEquals(2, environmentHistoryList.size());
        for (EnvironmentHistory eh : environmentHistoryList) {
            assertEquals(testPlanId, eh.getPlanId());
        }
        assertTrue(environmentHistoryList.get(0).getMeasuredAt().isAfter(environmentHistoryList.get(1).getMeasuredAt()));
    }

    @Test
    void 기간별_환경_측정_이력_조회() {
        LocalDateTime testStartDate = LocalDateTime.of(2026, 10, 1, 0, 0);
        LocalDateTime testEndDate = LocalDateTime.of(2026, 10, 4, 0, 0);

        List<EnvironmentHistory> environmentHistoryList = environmentHistoryRepository.findEnvironmentsByPlanId(testPlanId, testStartDate, testEndDate);

        assertEquals(2, environmentHistoryList.size());
        for (EnvironmentHistory eh : environmentHistoryList) {
            assertEquals(testPlanId, eh.getPlanId());
            assertTrue(eh.getMeasuredAt().isAfter(testStartDate.minusDays(1)));
            assertTrue(eh.getMeasuredAt().isBefore(testEndDate.plusDays(1)));
        }
    }

    @Test
    void 이력_없는_작기_조회_시_빈_결과() {
        assertNull(environmentHistoryRepository.findCurrentEnvironmentByPlanId(emptyPlanId));
        assertTrue(environmentHistoryRepository.findEnvironmentsByPlanId(emptyPlanId, null, null).isEmpty());
    }

    @Test
    void 온실_환경변화_등록() {
        EnvironmentHistory newEnvironmentHistory = EnvironmentHistory.builder()
                .planId(testPlanId)
                .measuredAt(LocalDateTime.now().withNano(0))
                .temperature(25.5)
                .humidity(65.2)
                .co2(450.0)
                .radiation(300.0)
                .light(12000.0)
                .soilTemperature(22.5)
                .soilMoisture(35.0)
                .soilEc(1.8)
                .soilPh(6.5)
                .build();

        environmentHistoryRepository.addEnvironmentHistory(newEnvironmentHistory);

        EnvironmentHistory curEnvironmentHistory = environmentHistoryRepository.findCurrentEnvironmentByPlanId(testPlanId);

        assertThat(curEnvironmentHistory)
                .usingRecursiveComparison()
                .ignoringFields("environmentHistoryId")
                .isEqualTo(newEnvironmentHistory);
    }

}