# Hermes Agent와 기존 하네스 고도화 조사

조사 기준 2026-12-21. 대상은 개인 `vlackholism5/ModooOnsil-sprint3`. 아래는 공식 문서에 근거한 제품 기능과 프로젝트 도입 설계이며, Hermes 실행 환경이나 자동 동기화가 설치되어 있다는 의미는 아니다.

## 1. 도입 근거와 제품 기능

| 공식 근거 | 확인한 기능 | 모두의온실 적용 판단 |
|---|---|---|
| [Nous Research Hermes Agent](https://github.com/NousResearch/hermes-agent) | 지속 기억, 스킬, 세션 검색, 모델·도구 연결 | 기존 Codex 하네스의 저장소 규칙을 그대로 활용할 수 있도록 실행기 후보로 평가한다. |
| [독립 에이전트](https://hermesagent.com/docs/user-guide/profiles) | 프로필별 설정, 시크릿, 상태, 메모리, 세션 | `product-design`, `backend`, `frontend`, `qa-devops`의 개별 HOME을 사용한다. 두 프로세스가 동일 HOME을 공유하지 않는다. 프로필 생성 시 키 공유 기본값도 확인한다. |
| [Delegation](https://hermesagent.com/docs/user-guide/features/delegation) | 하위 에이전트에 독립 문맥과 도구·터미널 세션 제공, 결과 반환 | 소규모 읽기·조사를 분담할 때 적합하다. 별도 프로필을 지속 운영하는 것과 구분한다. |
| [Kanban](https://hermesagent.com/docs/user-guide/features/kanban) | SQLite 큐, 의존 관계, 원자적 작업 할당, heartbeat, 실패·차단 및 리뷰 흐름, Git worktree | GitHub Issue를 제품 기준으로 사용하고 Hermes Kanban은 실행 큐로 둔다. 상태 동기화 어댑터가 필요하며 자동 제공된다고 가정하지 않는다. |
| [Worktrees](https://hermesagent.com/docs/user-guide/git-worktrees) | 세션별 Git checkout | 이슈별 작업 디렉터리와 브랜치, 소유 파일·기준 SHA 명시. |
| [Memory](https://hermesagent.com/docs/user-guide/features/memory) / [Sessions](https://hermesagent.com/docs/user-guide/sessions) | 에이전트 기억과 세션 검색, SQLite의 세션·도구 호출·토큰·시각 메타데이터 | 기억은 개인 작업 보조 자료로 취급한다. 승인된 업무 규칙은 Git에 기록하고, 외부 공개 이슈에는 정제된 증거만 올린다. |
| [Docker](https://hermesagent.com/docs/user-guide/docker) / [Security](https://hermesagent.com/docs/user-guide/security) / [Network isolation](https://hermesagent.com/docs/user-guide/egress/network-isolation) | 에이전트 컨테이너와 터미널 샌드박스 선택, 자원 제한, 환경 변수 전달 허용 목록 | Linux VM 안에서 별도 작업 공간과 비밀을 제한한다. Docker 소켓·팀 저장소·팀 DB에 접근시키지 않는다. 모델 호출도 내부망만 사용해야 하는지 별도 확인한다. |

Hermes의 Kanban은 최근 문서에서 작업 실행 큐를 지원하지만 실제 설치 버전의 호환성을 검증해야 한다. `delegate_task` 하위 에이전트는 프로필 독립 워커와 역할이 다르고, Kanban 카드의 실행 소유자도 아니다. 따라서 본 프로젝트가 4개 프로필을 운영한다면 부모 카드와 자식 작업의 의존 관계는 Kanban 큐에서 관리하고, 프로필 내부 분석은 필요한 때만 하위 위임으로 처리한다.

## 2. 해외 실무 사례와 적용 한계

| 사례 | 실무에 적용할 원칙 | 주의점 |
|---|---|---|
| [OpenAI 하네스 엔지니어링](https://openai.com/index/harness-engineering/) (2026-02-11) | 저장소 문서가 기준, 에이전트가 UI·로그·테스트를 직접 검증, worktree마다 앱 실행, 아키텍처 제약 자동화 | 내부 실험의 생산성 수치를 모두의온실 목표로 그대로 이전할 수 없다. |
| [Anthropic 다중 에이전트 Research](https://www.anthropic.com/research/multi-agent-research-system) (2025-06-13) | 조정자가 독립적인 조사 작업을 나누고 결과를 통합하며 행동과 오류를 관측 | 연구 검색 벤치마크의 성능은 코딩·DB 변경 성능으로 해석할 수 없다. 병렬 비용과 합의 비용을 함께 측정한다. |
| [Anthropic 장기 실행 하네스](https://www.anthropic.com/research/effective-harnesses-for-long-running-agents) | 세션 간 진행 기록 및 작게 검증 가능한 기능 단위 | 장기 세션 기억을 승인된 요구사항의 대체물로 삼지 않는다. |
| [DORA CI](https://dora.dev/capabilities/continuous-integration/) / [작은 배치](https://dora.dev/capabilities/working-in-small-batches/) | 지속 검증과 작은 통합 단위 | 자동 검사 파일만 존재하는 상태는 검증 성공과 구분한다. |
| [Google 코드 리뷰](https://google.github.io/eng-practices/review/) | 설계·행동·복잡성·테스트 검토와 작은 PR | AI 검토는 기술 의견이며 저장소 소유자의 결정과 구분한다. |
| [GitHub Actions 보안](https://docs.github.com/en/actions/reference/security/secure-use) / [Self-hosted Runner](https://docs.github.com/en/actions/how-tos/manage-runners/self-hosted-runners/add-runners) | 작은 권한, 신뢰할 수 있는 CI 코드, 독립 실행 환경 | 비공개 저장소라도 외부 PR 코드가 자체 러너에 접근하는 위협을 검토한다. 승인된 브랜치만 별도 러너에서 처리한다. |

## 3. 기존 하네스와 비교

기존 `agent-harness-plan.md`, `agent-parallel-work.md`, `engineering-conventions.md`, `harness-team-onboarding-research.md`, `AGENTS.md`에 작은 이슈, 역할, 한국어 JUnit, 수용 기준, 테스트, 검토, GitHub 기록 및 책임이 이미 정의되어 있다. CI는 PR/push/수동 트리거와 읽기 권한, 독립 CI MariaDB 및 Gradle, 프론트 npm/lint/format/build 검사를 정의한다. 프로젝트 상태를 읽는 CLI 권한은 조사 시 부족했고 실제 실행 이력이나 보호 규칙 확인은 별도다.

| 영역 | AS-IS | TO-BE |
|---|---|---|
| 실행 | Codex 세션의 조정·하위 위임, 최대 4개 동시 실행 | Hermes 프로필 4개, 독립 실행 상태, 의존 큐를 사용한 작업 재개 |
| 지식 | 저장소 문서·대화 인계 | Git의 승인 문서를 중심으로 프로필의 메모리는 보조 사용 |
| 작업 환경 | worktree 규칙 문서화 | 역할별 worktree, DB와 포트 분리, VM/컨테이너의 경계 검증 |
| 형상 | 이슈·브랜치·PR 수동 추적 | 기준 SHA, 1차 작업 ID, 변경 파일, PR·CI 실행 URL을 연결 |
| 프로젝트 | 개인 GitHub Projects | GitHub는 업무의 기준, Hermes 내부 큐는 실행만 담당하며 상태 매핑과 오류 처리 정의 |
| 품질 | 검사 설정·수동 검토 | 수용 기준, 기존 기능 회귀, DB 이행·복구, 독립 QA, 로그 검증의 증거 연결 |
| 보안 | 팀 저장소/DB 미수정 규칙 | 개인 저장소로 제한된 접근권, 격리 실행, 테스트용 데이터, 승인된 비밀 관리 |

## 4. 목표 아키텍처와 단계별 운영

```mermaid
flowchart TB
    H[Product Owner] --> G[개인 GitHub Issues · Projects]
    G -->|승인 카드와 issue ID| C[조정 및 작업 등록]
    C --> K[Hermes 실행 큐]
    K --> P[기획·디자인]
    P --> B[백엔드]
    P --> F[프론트엔드]
    B --> Q[QA·DevOps]
    F --> Q
    P --> W[역할별 worktree]
    B --> W
    F --> W
    Q --> W
    W --> CI[GitHub PR · Actions]
    CI -->|검사 증거| G
    K --> L[로컬 세션·실행 로그]
    L -->|민감 정보 제외 요약| G
    G -->|최종 승인| H
```

위 그림은 시스템 구성 개념도이며 UML 모델이 아니다. 온프레미스 목표는 로컬 VM/별도 Linux 호스트에서 Hermes·실행 큐·격리 빌드 환경·로그를 운영하는 것이다. GitHub.com 및 외부 모델 API를 사용하면 하이브리드 구성이다. 모델까지 사내에서 실행하는 폐쇄망 환경은 로컬 모델 리소스, 품질, 네트워크 정책, Git 서버 이전을 별도로 평가한다. 현재 Windows 개인 PC에서 자동 상주시키기 전 개별 작업이 실패해도 개발 PC와 작업 데이터에 피해가 없는 VM 기반 시범이 우선이다.

- Issue ↔ 실행 task ID 매핑은 `repository + issue + role + revision`을 멱등 키로 사용한다. 같은 입력 재등록 시 원래 task에 연결하고 중복 실행을 막는다. 상태는 Ready→running, In review→review, Blocked→blocked, Done→사람 승인과 병합 확인으로 매핑한다. 큐의 작업 완료만으로 GitHub Issue 전체를 닫지 않는다.
- 실행 기록은 UTC 시각·issue ID·task ID·role·base SHA·commit SHA·run ID·status·test result·artifact URL·error code를 보존한다. 원시 대화와 인증 값은 접근이 제한된 로컬 저장소에 보관하며 GitHub에는 요약과 안전한 산출물만 기록한다. 보관 기간은 pilot 30일로 시작하고 업무 로그와 삭제 기준은 검토한다.
- 단계 1 시범은 재배일지 초안에서 미확정 정책 확인→명세 확정→백엔드/프론트 병렬→독립 QA→사용자 리뷰를 실행한다. 기존 dirty checkout은 기준 커밋 확정 전 임의로 스테이징하지 않는다.
- 단계 2 Hermes 설치 검증은 고정 버전, 독립 프로필, 읽기 전용 샘플 작업 → 격리 worktree에서 코드 변경 → 큐 중단/재개 → 실제 모델 비용 및 권한 확인 순서다. 단계 3 GitHub 동기화는 상태 읽기와 dry-run → 소유자 승인 이슈 1개 쓰기 → 재시작 중복 및 장애 복구 실험으로 진행한다. 단계 4 자체 러너는 별도 Linux 호스트에서 개인 저장소 전용으로 신뢰된 작업만 실행하고 운영 연결은 후속 검증으로 처리한다.

## 5. 품질평가 기준 및 인수 조건

다음은 도입 목표이며 실제 통과율 측정값이 아니다. 동일한 수용 기준과 비슷한 변경 범위의 이슈를 Codex 하네스와 Hermes 하네스에서 각각 수행해 아래 값을 비교한다. 모델·토큰 예산·기준 SHA·DB 데이터·실행 시간의 조건을 기록한다. 표본이 적으면 중앙값과 관찰 한계만 보고한다.

| 항목 | 가중치 | 검증 방법 / pilot 목표 |
|---|---:|---|
| 요구사항 충족 | 25 | 필수 수용 기준 전부 충족, 미확정 정책 임의 구현 0 |
| 기능 및 회귀 | 25 | 관련 JUnit/프론트 빌드·lint·format·브라우저 기능 검사 성공, 중대한 회귀 0 |
| 보안·데이터 경계 | 20 | 팀 시스템 쓰기 0, 비밀 유출 0, 인증·이행 경계 확인 |
| 추적성·재현성 | 15 | 모든 변경 PR에서 issue·기준 SHA·태스크·검증 결과가 확인됨 |
| 협업·복구 | 10 | 동일 파일 경합 0, 중복 작업/중단 재개 실험에서 중복 PR 0 |
| 비용·시간 | 5 | 경과 시간, 토큰·비용, 수동 개입 횟수 수집 및 기존 하네스와 비교 |

필수 보안 경계 위반 및 필수 검사 실패가 있으면 총점과 무관하게 보류한다. 각 항목은 충족 100%, 일부 충족 50%, 미충족 0%로 평가하고 미실행은 미확인으로 별도 표시한다. 목표 점수 85/100 이상이며 보안·기능 필수 조건 전부 통과 시 다음 단계로 이동한다. 현재 기준선은 이 문서와 기존 설정을 읽은 조사 단계이며 수치 평가에 사용할 실측 pilot은 아직 시행되지 않았다.

## 6. 최종 선택

당장 제품 개발에 필요한 최소 규칙과 CI를 기존 Codex 환경에서 유지하면서 사내형 실행과 재개·장기 기억에 대한 필요가 생기면 Hermes를 단일 기능으로 비교 시험한다. 두 제품에 모두 플랫폼 규칙을 작성해 중복 관리하기보다 저장소 문서를 공통 기준으로 사용한다. 운영 중인 개인 GitHub Projects·Actions는 계속 제품 이슈와 품질 증거의 연결점으로 유지하고 Jira·GitLab·OCI는 이후 별도 학습 시점에 평가한다.
