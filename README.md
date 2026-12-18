# 모두의온실 · 3차 스프린트 개인 작업

2차 `918be88`을 기준으로 시작했습니다. 팀 `ModooOnsil_BE`의 `4842bed`까지 Thymeleaf 제거, API 전용화와 JWT 관련 변경을 개인 `backend`에 반영했습니다. 이후 팀의 Swagger와 테스트 변경은 포함하지 않았습니다. 독립 React 앱은 `frontend`, 참고용 기존 화면은 `legacy-ui`에 있습니다. `legacy-ui`는 앱 빌드에 포함되지 않습니다.

## 실행 (Windows PowerShell)

JDK 21, Node.js 24 이상, Docker Desktop이 필요합니다. Docker Desktop을 실행하고 저장소 루트에서:

```powershell
docker compose up -d --wait
cd backend
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

새 `.env`를 만드는 경우 `JWT_SECRET_KEY`를 충분히 긴 무작위 개발용 값으로 교체합니다. 실제 비밀값은 커밋하지 않습니다. 기존에 생성한 `.env`에는 별도의 로컬 값이 설정되어 있습니다.

```powershell
.\gradlew.bat bootRun
```

별도 PowerShell에서:

```powershell
cd frontend
npm ci
npm run dev
```

React는 `http://localhost:5173`, API는 `http://localhost:18881`, MariaDB는 로컬 포트 13307입니다. 개발 서버의 `/api` 요청은 백엔드에 프록시됩니다. 로그인은 `POST /api/auth/login` JSON 요청이고 성공 시 `Authorization` 응답 헤더에 토큰을 반환합니다. 프론트 로그인 화면과 토큰 관리 기능은 아직 구현하지 않았습니다. 서버 포트를 변경하면 `frontend/vite.config.ts`의 프록시 대상도 맞추세요.

DB 볼륨 최초 생성 시 개발·테스트용 schema와 fixtures가 실행됩니다. 스키마에는 테이블 삭제가 포함되어 있으므로 기존 DB에 직접 실행하지 마세요. 저장소 루트에서 `docker compose down`을 실행하면 데이터 볼륨은 유지한 채 DB가 중지됩니다.

## 검증

```powershell
cd backend
.\gradlew.bat test
cd ../frontend
npm run lint
npm run build
```

테스트는 개인 개발·테스트용 DB를 사용해야 합니다. GitHub Actions는 백엔드와 프론트엔드를 별도 작업으로 검사하며 팀 배포를 실행하지 않습니다. JWT 테스트용 CI 키는 운영용이 아닙니다. CORS 기본 허용 출처는 `http://localhost:5173`과 `http://127.0.0.1:5173`이며 별도 배포 시 `APP_CORS_ALLOWED_ORIGIN`을 실제 허용 출처로 설정하고 인증 정책을 재검토해야 합니다.

모바일 UI 명세 작성과 이관 순서는 [실행 계획](docs/sprint3-execution-plan.md)을 참고하세요. `origin`은 개인 저장소이고 `upstream`은 팀의 2차 원본입니다.
