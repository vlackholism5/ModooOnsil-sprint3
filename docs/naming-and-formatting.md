# 명명·기호 컨벤션과 자동 검사 범위

사용자 결정: React·TypeScript 문장 끝 세미콜론 사용. 기존 KRDS 파일을 보존하며 새 파일부터 적용한다. 언어 문법과 협업 관례를 구분하고, 외부 API JSON·DB 등 기존 계약의 이름은 임의로 바꾸지 않는다. 아래 명명 규칙은 이 프로젝트 기준이며 모든 조직의 유일한 기준은 아니다.

## Java

| 대상 | 기준 | 예시 |
|---|---|---|
| 패키지 | 소문자, 도메인 중심 | `kr.swdl.modooonsil.cultivation` |
| 클래스·인터페이스·enum 타입 | PascalCase | `CultivationDiary`, `DraftRepository` |
| 메서드·일반 필드·지역 변수 | camelCase | `saveDraft`, `memberId` |
| 공유 상수 `static final` | UPPER_SNAKE_CASE | `MAX_DRAFT_COUNT` |
| 테스트 | 새 JUnit 메서드는 영어 camelCase와 한국어 `@DisplayName` | `saveDraftReturnsConflict`, `@DisplayName("오래된 버전이면 충돌한다")` |

Java 문자열은 `"초안"`, 문자 하나는 `'가'`처럼 문법상 구별한다. 문장 끝 세미콜론은 Java 문법에 따른다. 식별자는 대소문자를 구분한다. `_`는 상수에서 단어 구분에 사용하고 일반 식별자에는 가급적 사용하지 않는다. 기존 한국어 테스트 메서드 이름은 무리하게 일괄 변경하지 않는다. [Google Java 명명 가이드](https://google.github.io/styleguide/javaguide.html), [Oracle Java 이름 설명](https://docs.oracle.com/javase/tutorial/java/nutsandbolts/variables.html).

## React·TypeScript

| 대상 | 기준 | 예시 |
|---|---|---|
| React 컴포넌트와 컴포넌트 파일 | PascalCase | `DiaryDraftPage`, `DiaryDraftPage.tsx` |
| 훅 | `use` + 대문자로 시작 | `useDiaryDraft` |
| 함수·변수·속성 | camelCase | `saveDraft`, `draftId` |
| 타입·인터페이스 | PascalCase | `DraftResponse` |
| 모듈 전역의 고정 상수 | UPPER_SNAKE_CASE 권장 | `MAX_DRAFT_COUNT` |
| HTML·JSX 기본 태그 | 소문자 | `<button>`, `<nav>` |

JS/TS 식별자는 대소문자를 구분한다. React에서 사용자 정의 JSX 컴포넌트와 훅 이름은 프레임워크의 규칙과 연결된다. [React 훅·컴포넌트 이름](https://react.dev/learn/reusing-logic-with-custom-hooks).

```tsx
interface DraftSummary {
  draftId: number;
  title: string;
}

const MAX_DRAFT_COUNT = 10;

function DraftTitle({ title }: { title: string }) {
  return <h2 className="draft-title">{title}</h2>;
}
```

예시의 `MAX_DRAFT_COUNT`는 명명법 예시일 뿐 실제 초안 개수 제한 정책이 아니다. JS/TS 문자열과 JSX 속성은 큰따옴표를 기본으로 하되 Prettier가 이스케이프를 줄이기 위해 다른 따옴표를 선택할 수 있다. JSX 따옴표는 별도 기본 옵션을 따른다. JSON 키·문자열은 큰따옴표가 문법상 필수이고 후행 쉼표를 허용하지 않는다. `:`는 타입 표기·객체 속성 등 문법이며 임의로 뺄 수 없다. `;`는 사용자 결정에 따라 JS/TS에서 사용하며 포맷터가 문맥에 맞게 처리한다. [Prettier 옵션](https://prettier.io/docs/options).

## 자동 검사와 한계

- 프론트 Prettier: `semi: true`, 큰따옴표 기본. `npm run format:check`가 검사한 소스의 세미콜론·따옴표·들여쓰기를 확인한다. 기존 7개 파일의 이행을 마쳐 현재 `src` 소스별 포맷 예외는 없다.
- Oxlint: 훅 규칙과 JSX 사용자 정의 컴포넌트의 PascalCase를 검사한다. 소문자로 시작하는 JSX 태그는 HTML 태그로 해석될 수 있어 이 규칙은 컴포넌트 오타로 잡지 못한다. 모든 변수·타입·파일명과 훅 이름을 포괄해 강제하는 것도 아니다. TypeScript 컴파일러와 리뷰를 병행한다.
- Java Checkstyle: 타입·메서드·멤버·지역 변수·상수·패키지 이름 및 import 검사. 기존 한국어 테스트 메서드 사용 파일은 `suppressions.xml`의 파일/검사별 예외가 있고, 그 파일의 같은 종류의 신규 위반도 가려질 수 있다. 메서드 예외가 있는 테스트에서 새 테스트를 추가해도 자동 명명 검사에서 빠질 수 있으므로 리뷰한다. `@DisplayName`의 한국어 내용은 자동 검사하지 않는다.
- Java 문자열·문자·세미콜론은 컴파일러 문법 검증 대상이다. Java 전용 자동 포맷터 Spotless + Eclipse를 설정했으며 기존 Java 파일의 포맷 예외는 정리했다. 별도의 따옴표 스타일 검사기는 설정하지 않았다. EditorConfig는 지원 편집기의 기본 입력을 돕지만 전 파일 자동 검사기는 아니다.
- `npm run lint`, `npm run format:check`, `npm run build`, `backend`에서 `./gradlew.bat checkstyleMain checkstyleTest`로 로컬 확인. CI가 실행됐는지와 로컬 검증은 구분한다.

Java·프론트 포맷 예외의 현황과 단계별 이행 방법은 [포맷 정리 계획](formatting-migration-plan.md)을 따른다.
