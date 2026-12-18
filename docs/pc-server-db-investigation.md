# 기존 PC 화면 서버·DB 확인 기록

## 조사 범위와 결론

2026-12-18 기준 2차 원본 `AgriBioLab/ModooOnsil`의 `918be88` 코드·CI 설정, GitHub Actions 실행 기록과 개인 작업본의 현재 파일을 정적 확인했다. 실제 운영 서버·DB에 로그인하거나 데이터를 조회하지 않았다.

| 구분 | 확인 결과 | 근거와 한계 |
|---|---|---|
| PC 화면 서버 | 2차 Spring Boot 앱이 Thymeleaf 화면과 JSON API를 함께 제공하는 구조 | 원본 `GreenhouseController`의 `/greenhouses`가 `greenhouse/greenhouseList` 반환, 원본 `application.yml`의 Thymeleaf 설정, 기존 `greenhouse.js`의 상대 경로 `/api/greenhouses`. 이것만으로 현재 실제 운영 중인 인스턴스를 증명하지 못한다. |
| 배포 대상 | 원본 GitHub Actions는 `master`의 성공 빌드 후 AWS EC2에 JAR을 배포하고 HTTP 헬스체크하도록 설정 | `ModooOnsil/.github/workflows/ci.yml`. 2026-11-30 master 실행 [46393545392](https://github.com/AgriBioLab/ModooOnsil/actions/runs/46393545392)의 배포 단계가 성공으로 기록됨. 현재도 같은 서버·버전이 실행 중인지는 확인 불가. |
| PC 인증 | 원본은 `/login` 폼 로그인과 서버 세션 기반; `/api/**`는 인증 필요 | 원본 `SecurityConfig`. 현재 개인 API는 JWT 방식으로 변경되어 기존 PC 인증과 바로 호환되지 않는다. |
| DB 종류 | 원본 빌드와 설정은 MariaDB 드라이버 및 JDBC 사용 | DB 접속 URL·사용자·비밀번호는 `DB_URL` 등 환경변수 또는 실행 위치의 `.env`에서 주입. 운영 DB 서버·스키마·계정은 코드에서 확정 불가. |
| CI DB | Actions는 테스트 전용 로컬 MariaDB와 `.github/sql/schema.sql`, `fixtures.sql`을 사용 | CI용 데이터베이스다. 운영 DB와 동일하다는 근거는 없다. |
| 개인 DB | 개인 작업본 `compose.yaml`은 로컬 13307의 별도 MariaDB를 설정 | 개발용이며 Docker 엔진 미실행으로 실제 기동·연결은 미검증. 운영 DB가 아니다. |

원본 폴더에는 `.env`가 존재하지만, 그 값이 로컬용인지 운영용인지와 실제 서버에서 사용되는지 확인되지 않았다. 비밀값은 이 문서에 기록하지 않는다. 운영 DB 식별을 위해서는 담당자가 운영 호스트의 서비스 설정·비밀 저장소 및 접속 대상을 권한에 따라 확인해야 한다.

## PC 유지 전 확인할 항목

1. 현재 PC 서비스 URL·실행 서버·배포 커밋 및 실행 중인 프로세스 확인.
2. 해당 프로세스의 DB 환경과 스키마 버전, 데이터 소유 주체를 담당자가 확인. 자격증명은 공유 문서에 기록하지 않음.
3. PC 로그인·온실 목록/상세와 API의 실제 요청·응답을 테스트 계정으로 검증.
4. PC 세션을 유지할지, 별도 제공 계층을 둘지 결정하고 신규 JWT API와의 호환·인가·CSRF·DB 쓰기 책임을 설계.
5. PC와 모바일이 동일 데이터를 사용하는 경우 트랜잭션·동시 수정·이관·롤백을 검증. 현재 공용 DB 공유는 확정되지 않음.
