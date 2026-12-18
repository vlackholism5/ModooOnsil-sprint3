package kr.swdl.modooonsil.environment.repository;

import kr.swdl.modooonsil.environment.domain.EnvironmentIssue;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 온실 환경 이슈 MyBatis 매퍼.
 */
@Mapper
public interface EnvironmentIssueRepository {

    List<EnvironmentIssue> findAll(
            @Param("memberId") Long memberId,
            @Param("planId") Long planId,
            @Param("issueStatus") String issueStatus
    );

    EnvironmentIssue findByMemberIdAndIssueId(
            @Param("memberId") Long memberId,
            @Param("issueId") Long issueId
    );

    int updateAction(
            @Param("issueId") Long issueId,
            @Param("issueStatus") String issueStatus,
            @Param("actionContent") String actionContent,
            @Param("actionCompletedAt") LocalDateTime actionCompletedAt
    );
}
