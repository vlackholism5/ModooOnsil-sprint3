# 개인 프로젝트 작업 지침

이 저장소는 개인 3차 스프린트 작업본이다. 시작 시 `git status --short`를 확인하고 기존 사용자 변경을 보존한다. origin은 개인 저장소, upstream은 팀 원본이다. 팀 저장소·공유 DB에 쓰지 않는다. 비밀값·개인정보를 기록하지 않는다.

- [Git 규칙](docs/git-conventions.md) · [신규 참여자 안내](docs/onboarding.md) · [기획·설계·개발 규칙](docs/engineering-conventions.md) · [병렬 에이전트 협업](docs/agent-parallel-work.md)
- [재배일지 요구사항·결정](docs/diary-draft-requirements.md) · [DB·API·이행 설계](docs/diary-draft-db-api-migration.md) · [하네스 조사](docs/harness-team-onboarding-research.md)
- 작업 전 범위·사용자 요구·기존 코드·관련 명세와 미결정 사항을 확인한다. 추정과 확정을 구분하고 변경 영향이 있는 정책은 임의로 확정하지 않는다.
- UI·API·DB의 계약과 권한을 확인한다. 관련 변경만 작게 적용하고 명시적 이유 없는 대규모 이동·형식 변경을 피한다.
- UML은 OMG UML 2.5.1의 의미를 따르며 목적에 맞게 선택한다. AS-IS/TO-BE는 동일 범위, 기존 스타일 일관성, 신규 요소 파란색. 편집 원본과 렌더링 결과를 보존하고 구조·시각·의미를 각각 검토한다. ERD는 UML과 별도 표기법이다.
- 에이전트 작업은 입력·산출물·파일 소유권을 정해 위임하고 같은 파일의 동시 쓰기를 피한다. 작업·검토·테스트 성공/실패/미실행과 미결정 사항을 구분해 보고한다.
- 변경에 필요한 검증을 실행하고 결과를 기록한다. DB 변경은 개인 격리 DB, 버전 관리 이행·복구 방안을 먼저 확인한다. `.github/sql/schema.sql`은 DROP을 포함하므로 기존 DB에 실행하지 않는다.
- 코드·문서·보드 변경은 요청 범위에 맞춰 진행한다. 배포·운영 DB 변경과 외부 사용자에게 보내는 메시지는 별도 승인 범위가 필요하다. AI 리뷰는 사람 승인과 구분한다.

- 사용자가 정한 운영 기준: 스프린트 목표와 칸반 흐름을 함께 사용한다. 신규·관련 변경 JUnit 테스트는 한국어 `@DisplayName`, Given–When–Then의 행동 구분 및 위험에 맞는 단위·통합 검증을 적용한다. 상세: [테스트 및 운영 규칙](docs/engineering-conventions.md).
- 명명과 기호 기준은 [명명·기호 컨벤션](docs/naming-and-formatting.md)을 따른다. React·TypeScript는 세미콜론을 사용하며 기존 포맷 제외 파일의 범위를 확인한다.
