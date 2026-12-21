# 개인 3차 스프린트 AI 협업 운영안

## 범위

기획·디자인, 백엔드, 프론트엔드, QA·CI/CD를 네 역할로 묶어 운영한다. 현재 세션에서는 주 에이전트를 포함해 최대 네 에이전트가 동시에 작업할 수 있다. 에이전트는 요청에 따라 생성되는 작업자이며 상시 독립 계정이나 사람 팀원으로 동작하지 않는다. 사용자가 우선순위와 최종 의사결정을 담당한다.

| 역할 | 담당 | 산출물 |
|---|---|---|
| 기획·디자인 | UI 명세, 흐름, 미확정 요구, 접근성·디자인 검토 | 화면 명세 및 검토 의견 |
| 백엔드 | API·인증·DB, 테스트와 계약 | 코드, API 계약, 테스트 결과 |
| 프론트엔드 | React UI, 상태·API 연결 | 코드, 빌드 및 화면 확인 결과 |
| QA·CI/CD | 기능 검증, 회귀 위험, CI 설정과 실행 결과 | 검증 내역 및 실패 원인 |

한 작업은 이슈의 목적·범위·완료 조건·담당 역할·의존성부터 기록한다. 코드 변경은 [Git 규칙](git-conventions.md)의 브랜치 형식과 PR로 연결하고, 변경 이유·검증·미해결 사항을 기록한다. PR은 기본적으로 초안으로 만든다. 작업 간 공유 파일과 DB 변경은 충돌·데이터 손상을 막기 위해 조정한다. API 계약 변경은 프론트와 백엔드가 같은 문서와 예시를 기준으로 검증한다.

작업 기록은 개인 GitHub의 Issues/Projects/PR/Actions 또는 개인 Jira와 GitHub 연결 중 선택한다. 어느 쪽도 아직 생성·연결하지 않았다. 외부 도구의 실제 프로젝트, 계정 권한과 연결 설정은 별도로 확인한다. 팀의 기존 3차 저장소와 Jira 보드에 작업을 자동 생성하지 않는다.

## 일반적인 작업 흐름

1. 이슈에 문제·범위·완료 조건·담당 역할과 관련 명세를 기록한다.
2. 독립 작업을 병렬로 분담한다. 서버 계약에 의존하는 화면 작업은 계약과 예시 데이터를 먼저 합의한다.
3. 작업 결과를 브랜치/PR에서 검토하고 QA가 테스트·실행 결과 및 미검증 항목을 남긴다.
4. CI 통과 및 사용자 검토 후 승인된 절차로 반영한다. 미해결 항목은 다음 이슈에 연결한다.

## 현재 상태

개인 저장소 `vlackholism5/ModooOnsil-sprint3`는 비공개이며 Issues가 활성화되어 있다. 다른 도구·보드의 연결과 권한은 미확인이다. 오라클 관련 `lib`의 정확한 제품·목적도 확인이 필요하다.

## 도구 비교 (2026-12-18 검토)

| 조합 | 작업 기록 | CI | 장점 | 확인할 점 |
|---|---|---|---|---|
| GitHub Issues + Projects + Actions | 개인 GitHub 이슈·보드·PR | GitHub Actions | 현재 개인 저장소와 CI 설정을 그대로 사용 | Projects 권한·계정 사용량과 실제 CI 설정 확인 |
| Jira + GitHub | Jira 이슈·보드와 GitHub 브랜치·PR 연결 | GitHub Actions | Jira 이슈 키로 개발 작업 추적, Jira 사용 경험 | 개인 Jira 프로젝트·연결 앱·권한 설정 및 관리 필요. 팀의 기존 보드와 분리 |
| GitLab | GitLab 이슈·보드·MR | GitLab CI/CD | GitLab에서 코드·작업·파이프라인을 운영 | 새 저장소·연결과 GitHub Actions 설정 이전 필요. 기존 개인 GitHub와 기록 동기화 정책 결정 |

혼자 진행하고 이미 GitHub를 사용하므로 GitHub만으로 시작하는 안을 추천한다. Jira 학습이 우선이라면 개인 Jira 프로젝트와 GitHub 조합이 적합하다. GitLab을 학습하려면 별도 이전 범위를 정한다. 기능·사용량·요금은 계정과 플랜별로 확인한다.

Oracle의 CI/CD 서비스 중 하나인 [OCI DevOps](https://docs.oracle.com/iaas/Content/devops/using/devops_overview.htm)는 빌드와 배포 파이프라인을 제공하며 GitHub/GitLab을 외부 저장소로 연계할 수 있다. 사용자가 말한 `lib`가 이것인지는 확인되지 않았다. Jenkins, GitHub Actions, GitLab CI도 CI/CD 도구이므로 제품명을 확인해야 한다. 현재 Oracle Cloud를 구축하거나 연결하지 않았다.

참고: [GitHub Projects](https://docs.github.com/en/issues/planning-and-tracking-with-projects/learning-about-projects/about-projects), [Jira와 GitHub 연결](https://support.atlassian.com/jira-cloud-administration/docs/integrate-with-github), [GitLab MR](https://docs.gitlab.com/user/project/merge_requests/), [OCI DevOps 소개](https://docs.oracle.com/en-us/iaas/Content/GSG/Reference/getting-started-as-devops.htm).
