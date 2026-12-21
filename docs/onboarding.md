# 신규 참여자 온보딩

이 프로젝트는 팀 원본과 분리된 개인 3차 스프린트 작업본이다. 시작점: [작업 지침](../AGENTS.md), [기획·개발 규칙](engineering-conventions.md), [병렬 작업](agent-parallel-work.md). 기존 `README.md`는 기본 실행 정보를 포함하지만 일부 화면 구현 설명이 오래됐을 수 있으므로 현재 코드와 함께 확인한다.

## 1. 구조와 작업 경계

- `backend/`: Spring Boot API, Security/JWT, MyBatis. `frontend/`: React·TypeScript·Vite, KRDS 작업. `legacy-ui/`: 기존 화면 참고 자료(현재 앱 빌드 포함 여부와 실제 PC 운영 경로는 별도 확인).
- `docs/`, `diagrams/`: 명세·설계 및 다이어그램. 설계 후보와 확정 정책을 구분한다.
- `origin`은 개인 저장소, `upstream`은 팀 원본. 시작 전 `git status --short`, `git remote -v`로 확인하고 기존 변경을 보존한다. 팀 공유 DB에 접속하거나 변경하는 것은 기본 작업 범위가 아니다.
- 이 문서는 온보딩 제안이며 새 인원이 재현해 검증한 기록은 아직 없다.

## 2. Windows 로컬 실행

JDK 21, Node.js 24, Docker Desktop을 준비한다. 환경변수 값은 개인 개발용으로 만들고 비밀을 Git이나 이슈에 적지 않는다. DB 볼륨 최초 생성 시 초기화 스크립트가 수행된다. 스크립트에는 DROP이 있어 기존 DB에 직접 재실행하지 않는다.

```powershell
# 저장소 루트
 docker compose up -d --wait
 cd backend
 if (-not (Test-Path .env)) { Copy-Item .env.example .env }
 # .env의 JWT_SECRET_KEY를 충분히 긴 개인 개발용 값으로 설정
 .\gradlew.bat bootRun
```

별도 터미널에서:

```powershell
cd frontend
npm ci
npm run dev
```

기본값은 프론트 `http://localhost:5173`, API `http://localhost:18881`, 로컬 MariaDB `127.0.0.1:13307`이다. 포트·환경 설정이 바뀌었다면 실제 설정을 기준으로 확인한다. DB 중지 `docker compose down`은 기본적으로 볼륨을 유지한다. 볼륨 삭제는 데이터 손실을 유발한다.

## 3. 검증과 기록

```powershell
# backend 디렉터리
.\gradlew.bat test
# frontend 디렉터리
npm run lint
npm run build
```

백엔드 통합 테스트는 별도의 로컬 테스트 DB와 환경설정이 필요할 수 있다. 위 명령을 이 문서 작성 시 모두 실행해 검증한 것은 아니다. CI 설정은 `.github/workflows/ci.yml`을 확인한다. 테스트 실행 성공·실패와 실행하지 못한 항목을 구분해 이슈/PR에 기록한다.

첫 작업은 기존 이슈에서 범위·수용 기준을 확인하고 관련 문서와 연결한다. 코드 변경 전에 변경 파일의 기존 상태를 살펴보고, 작업 후 변경·검증·남은 위험을 기록한다. 실제 합류 시 각자 GitHub 계정과 필요한 최소 권한을 사용한다.

## 4. 로컬 OpenAPI 문서

기본 설정에서 OpenAPI 문서는 비활성화된다. 개발용 `local` 프로필을 명시하면 서버는 `127.0.0.1`에 바인딩되고 문서 경로는 로그인 없이 열 수 있다. 업무 API에는 기존 인증이 적용된다. `.env`와 로컬 DB 설정을 준비한 뒤 backend 디렉터리에서 실행한다.

```powershell
.\gradlew.bat bootRun --args='--spring.profiles.active=local'
```

기본 포트 사용 시 Swagger UI는 `http://127.0.0.1:18881/swagger-ui/index.html`, OpenAPI JSON은 `http://127.0.0.1:18881/v3/api-docs`이다. 이 프로필은 개인 로컬 개발용이며 배포 환경에 그대로 적용하지 않는다. 자동 생성된 명세는 계약의 정확성·인증·실제 API 동작에 대한 검토나 테스트를 대체하지 않는다.

## 5. Java 포맷 검사

`backend`에서 `.\gradlew.bat spotlessCheck`로 검사한다. 적용은 `.\gradlew.bat spotlessApply`지만 검사 대상 파일을 수정하므로 먼저 [예외·단계별 정리 계획](formatting-migration-plan.md)을 확인한다. 기존 Java 87개를 이행해 현재 Java 포맷 예외는 없다. `build`에도 검사가 연결된다.
