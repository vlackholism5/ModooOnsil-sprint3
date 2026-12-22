# React 화면 설계와 KRDS CSS·훅 적용 가이드

## 현재 상태와 원칙

기존 PC는 KRDS 정적 CSS/JS를 오버라이드했고 원본은 `legacy-ui/src/main/resources/static/vendor/krds`에 보관되어 있다. 현재 모바일 React는 자체 `frontend/src/index.css`를 쓰며 KRDS를 아직 연결하지 않았다. 기존 CSS가 새 React에 자동 적용된다고 가정하지 않는다. 적용 전에 기존 자산의 버전·라이선스·범위와 모바일 디자인/UI 명세를 확인한다.

## 공공 서비스의 KRDS를 React에서 쓰는 방법

[KRDS 공식 개발자 가이드](https://www.krds.go.kr/html/site/outline/outline_03.html)는 HTML/CSS/JavaScript로 구성된 HTML Component Kit과 React/Vue 설치 안내를 제공한다. React 사용법과 컴포넌트별 속성은 [공식 React Storybook](https://www.krds.go.kr/storybook/react/)에서 확인한다. 시스템 적용 자체가 접근성이나 공공 서비스 심사 통과를 보장하지 않으므로 실제 UI·키보드·화면 확대·대비를 별도로 검증한다. 공공기관 공식 표시나 로고는 사용 자격과 가이드를 확인하고 임의로 표시하지 않는다.

### 선택지 A: `krds-react` 컴포넌트 활용 — 모바일 시범 적용 후보

공식 가이드가 안내하는 패키지다. 2026-12-18 확인한 npm `krds-react`는 1.1.1이며 React 및 React DOM peer dependency가 `>=18.2.0`이다. 현재 프로젝트의 설치 React 버전과의 동작·스타일 충돌은 실제 설치 후 검증해야 한다. `@krds-ui/core` 등 이름이 비슷한 커뮤니티 패키지와 같은 것으로 취급하지 않는다. 버전·라이선스·유지보수 상태를 적용 시점에 다시 확인한다.

```powershell
cd C:\Users\pv\Desktop\ModooOnsil-sprint3\frontend
npm view krds-react version peerDependencies license
npm install krds-react@1.1.1
npm run lint
npm run build
```

위 설치는 **적용을 결정했을 때 실행할 예시**이며, 이 문서 작성만으로 설치하지 않았다. 설치하면 `package.json`과 `package-lock.json`을 함께 검토·커밋한다. npm 설치 위치는 `frontend`다.

npm 패키지의 1.1.1 README·타입 선언에서 확인한 불러오기 예시:

```tsx
// frontend/src/main.tsx: 프로젝트 CSS보다 먼저 라이브러리 CSS 적용
import 'krds-react/dist/index.css'
import './styles/krds-overrides.css'
```

```tsx
import { Button } from 'krds-react'

export function SearchButton() {
  return <Button type="submit" variant="primary" size="medium">검색</Button>
}
```

버튼은 폼 안에서만 `type="submit"`으로 사용한다. 컴포넌트별 필수 구조·속성·접근성은 해당 버전 Storybook과 타입 선언을 기준으로 확인한다. 위 코드는 안내용이며 현재 프로젝트에 설치하거나 빌드 검증하지 않았다. 기존 `index.css`의 전역 선택자·폰트·스타일과 라이브러리 CSS가 충돌할 수 있으므로 실제 import 순서와 범위를 정리한다. UI 자산·폰트·아이콘 라이선스도 따로 확인한다.

### 선택지 B: 기존 HTML Component Kit의 스타일을 React에 적용

[KRDS HTML Component Kit](https://github.com/KRDS-uiux/krds-uiux)은 `krds-uiux` 패키지와 HTML·CSS·JS 기반 리소스를 제공한다. 기존 PC의 `legacy-ui/.../vendor/krds`에는 CSS·폰트·JS가 있지만 버전과 원본의 변경 여부는 아직 확인되지 않았다. React 프로젝트로 필요한 스타일을 가져오려면 적용 버전·라이선스, CSS가 참조하는 폰트·아이콘·이미지 경로를 확인하고 모바일 빌드에서만 제공한다. KRDS 공식 가이드는 SCSS 경로 설정에 관한 별도 주의도 안내한다.

HTML 예제를 JSX로 옮길 때 `class`는 `className`으로 바꾸고, 반복 항목에는 안정적인 `key`를 사용한다. HTML Kit의 **원본 JavaScript를 전역 실행해 React가 관리하는 DOM을 동시에 조작하지 않는다**. 펼침·필터·모달은 React 상태와 접근성 속성으로 처리하고, 외부 스크립트가 꼭 필요한 경우에만 생명주기 초기화·정리와 포커스 동작을 검증한다.

### 프로젝트 오버라이드 방법

원본 패키지나 `node_modules` 파일을 수정하지 않는다. KRDS 스타일 뒤에 프로젝트 CSS를 불러오고, 로그인·온실 화면 범위에 한정해 필요한 항목만 조정한다. 색상·크기 값을 바꿀 때는 KRDS의 실제 버전별 토큰명과 영향 범위를 먼저 확인한다. 다음은 프로젝트 자체 클래스 범위를 보여주는 예시로 KRDS 공식 토큰명은 아니다.

```css
/* frontend/src/styles/krds-overrides.css */
.modoo-mobile .modoo-login-actions { margin-top: 1rem; }
```

새 React에 전역 KRDS CSS를 적용하더라도 기존 PC는 별도 화면·자산이므로 실제 배포 경계가 격리되어야 한다. 반대로 React 페이지 안에서는 CSS 리셋·폰트·컴포넌트 충돌이 있을 수 있어 로그인 버튼 하나부터 비교한다.

## Thymeleaf → React·TypeScript + REST 이관

| 기존 PC | 모바일 React 설계 |
|---|---|
| Thymeleaf 템플릿과 조각 `th:replace` | React Layout·Page·재사용 Component와 props |
| 서버 모델 값 `th:text`, `th:attr` | API JSON을 TypeScript `interface`로 정의하고 상태를 JSX에 표시 |
| 페이지 컨트롤러 반환 화면 | React Router 등 클라이언트 경로 후보. URL과 PC 공존 방식 결정 후 도입 |
| 화면 JS의 DOM 직접 조작 | `useState`·이벤트, 필요 시 effect와 요청 취소 |
| Spring 세션 폼 로그인 | 개인 API의 `POST /api/auth/login` JWT 헤더. PC 세션과의 호환은 별도 결정 |
| 같은 서버의 `fetch` | 모바일에서 `/api` 요청, 개발 Vite 프록시, 운영 출처·CORS·TLS 별도 설계 |

Node.js는 현재 **Vite 개발 서버, npm 의존성 설치, TypeScript 검사와 React 빌드**에 쓰인다. React는 브라우저에서 실행되며 Spring Boot가 REST API를 제공한다. 운영에서 Node 서버를 따로 둘지는 정적 호스팅·프록시·인증 설계에 따른 선택으로, 아직 확정되지 않았다. TypeScript 파일을 Spring이 직접 실행하는 구조도 아니다.

한 화면을 기준으로 `UI 명세 → 응답·오류 계약 → types/interface → Layout·Page·Component 분리 → 상태/훅 → API 연결 → 모바일·접근성·오류 테스트`를 반복한다. 일지 임시저장과 알림은 화면 작업 전에 데이터 모델·권한·충돌·발생 주체를 확정한다. 현재 앱은 React Router와 axios가 없고 fetch를 사용하므로 필요한 시점에 설치·버전 확인 후 도입한다.

## CSS와 훅의 책임

- **KRDS CSS:** 색상, 글꼴, 간격, 버튼/입력의 시각적 스타일을 제공한다. 공통 토큰과 필요한 CSS를 적용하고 컴포넌트에 의미 있는 `className`을 붙인다.
- **프로젝트 오버라이드:** KRDS 이후에 불러오는 별도 CSS에서 필요한 토큰·클래스만 제한된 범위로 조정한다. 공통 클래스 전역 덮어쓰기와 무분별한 `!important`를 피하고 PC 화면에 영향이 없는지 확인한다.
- **React 상태·이벤트:** 로그인 값·열림 여부·목록 상태를 `useState`와 이벤트로 관리한다. CSS의 클래스는 상태에 따라 선언적으로 바뀐다.
- **커스텀 훅:** 로그인 상태나 목록 조회처럼 재사용되는 상태·효과·요청 취소를 묶는 함수다. CSS 파일이 아니며 필요 없으면 만들지 않는다. Hooks는 컴포넌트/훅의 최상위에서 호출한다.
- **기존 KRDS JS:** 기존 코드가 DOM을 직접 바꾸는지 검토한다. React가 같은 요소의 DOM/상태를 함께 제어하면 충돌할 수 있으므로 가능한 상호작용은 React로 구현한다. 플러그인이 꼭 필요할 때는 ref·effect로 초기화/정리하고 React가 관리하는 DOM과 충돌을 테스트한다. 무조건 모든 KRDS 스크립트를 가져오지 않는다.

## 학습 가이드에 맞춘 구성 후보

```text
frontend/src/
  app/         앱 진입점과 향후 라우터
  layouts/     모바일 공통 틀
  pages/       로그인·온실 목록 등 화면
  components/  버튼·필터·카드 등 재사용 단위
  hooks/       필요한 경우 조회·상태 로직
  api/         요청·응답 계약
  types/       실제 응답에 맞춘 interface
  styles/      KRDS 연동 및 오버라이드
```

이 구조는 제안이며 현재 파일을 자동 이동하지 않았다. React 학습 가이드의 `useState`, 목록 `key`, `useEffect` cleanup, props/interface를 사용한다. `useEffect(..., [])`도 개발 Strict Mode에서는 추가 실행될 수 있다. 현재 `fetch`가 작동하므로 axios 도입은 학습·요구에 따라 결정하고 중복 클라이언트를 무조건 추가하지 않는다.

예: 필터 선택은 `useState`와 `<select value={...} onChange={...}>`가 관리하고 KRDS 클래스는 시각 표현에만 사용한다. `useGreenhouses`를 도입할 경우 토큰·필터·페이지를 입력받아 `items`, `loading`, `error`, `retry`를 반환하고 effect cleanup에서 `AbortController`로 이전 요청을 취소한다. 토큰 저장·로그아웃 동작은 정책 확정 전 지금의 메모리 기반을 유지한다.

## 적용 순서와 검사

1. UI 명세에서 PC 유지·모바일 범위, 공통 토큰·컴포넌트·레이아웃·상태 및 접근성 기준을 확정한다.
2. KRDS 버전과 필요한 CSS를 확인해 모바일 엔트리에서만 적용한다. 기존 PC의 CSS/JS 자산은 수정하지 않는다.
3. 로그인 입력·버튼 하나에 적용하고 포커스·레이블·오류·키보드·터치·대비를 비교한다. 기존 KRDS와 프로젝트 CSS의 우선순위를 확인한다.
4. 온실 카드·필터·페이지네이션으로 확장하고 상태·호출 로직을 반복되는 부분부터 훅으로 분리한다.
5. 실제 기기/브라우저, 화면 확대, 렌더링·요청 중복, 401/오류/빈 목록과 GitHub CI를 검증한다. React가 PC 경로를 덮어쓰지 않도록 배포 경계를 검증한다.
