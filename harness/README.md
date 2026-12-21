# 개인 3차 스프린트 작업 실행

Python 3.9 이상과 Git을 사용한다. Hermes나 Codex에서 동일한 작업 준비 도구를 사용할 수 있다. 스크립트는 에이전트를 호출하지 않고 작업 공간, 브랜치, 최소 이벤트 기록을 관리한다. 에이전트 실행 권한은 별도 실행 환경에서 설정한다.

1. 개인 저장소에서 `git status --short` 및 `git remote -v`를 확인하고 통합 담당자가 보존한 공통 기준 커밋을 선택한다. 기존 미커밋 KRDS 변경은 그대로 두며, 현재 작업 상태를 포함한 기준이 필요하면 선택적으로 검토한 파일만 별도 커밋에 반영한 뒤 SHA를 선정한다.
2. 승인된 작업에 이슈 번호와 역할을 지정한다. 동일한 기준 SHA를 지정하면 각 역할별 독립 worktree가 생성된다. 예시는 실제 이슈 17과 `BASE_SHA` 자리표시자를 사용한다.

```powershell
python harness/task.py start 17 planning --base BASE_SHA
python harness/task.py start 17 frontend --base BASE_SHA
python harness/task.py start 17 backend --base BASE_SHA
python harness/task.py start 17 qa --base BASE_SHA
```

기준 커밋과 별도의 미커밋 작업이 남아 있는 경우 기본 실행은 중단한다. 해당 변경이 새로운 worktree에 포함되지 않는 점을 검토하고 의도적으로 분리할 때만 `--allow-dirty-base`를 추가한다. 현재 작업을 임의로 저장하거나 옮기지 않는다. 같은 이슈와 역할은 재등록할 수 없다. 기존 worktree 재사용은 `show` 명령으로 확인한다.

3. 역할별 worktree에서 해당 문서와 `AGENTS.md`를 읽고 계약이 정해진 역할만 실행한다. 계획/디자인은 문서 및 다이어그램, 프론트는 `frontend/`, 백엔드는 `backend/`, QA는 독립적으로 테스트를 실행하고 CI와 하네스 관련 파일만 수정한다. 공유 파일 수정은 통합 담당자가 소유하고 별도 작업으로 조율한다. 역할 파일 목록은 `roles.json`을 참조한다. 실행 경로와 상태가 공유되는 프로세스 권한까지 제한하려면 별도 계정/컨테이너가 필요하다.

4. 검사 후 이벤트를 남긴다. 다음은 원래 저장소 루트에서 실행한다.

```powershell
python harness/task.py check 17 frontend
python harness/task.py record 17 frontend review
python harness/task.py show 17 frontend
```

상태는 `started`, `blocked`, `review`, `passed`, `failed`, `handed-off` 중 하나다. `passed`는 실제 테스트와 독립 검토 근거가 있을 때만 기록하며, 상태 스크립트 자체는 테스트를 실행하거나 합격을 판정하지 않는다. `check`는 Git 기준 커밋 이후 변경 및 미추적 파일 경로를 검사하고 경계를 위반하면 실패한다. 이는 사후 검사로, 파일 시스템 쓰기 권한을 강제하는 샌드박스는 아니다. 실행 명령·검증 결과와 미실행 항목은 PR 템플릿의 증거란에 작성한다.

5. GitHub에는 이슈와 PR, Actions 실행 결과를 연결한다. 대상은 개인 저장소로 고정하되, 이 도구는 GitHub API를 호출하거나 인증 토큰을 확인하지 않는다. 로컬 로그는 Git common directory의 `modoo-harness/<issue>-<role>/events.jsonl`에 UTC 시간, 이슈, 역할, 상태, 커밋만 기록한다. 자유 텍스트, 계정, 토큰, 원본 모델 대화는 저장하지 않는다. 로그를 보여주는 명령은 작업 경로도 출력하므로 외부에 그대로 공유하지 않는다.

6. 통합 담당자는 이슈와 역할별 결과를 검토하고 작업 완료 후 승인된 PR만 통합한다. worktree와 브랜치 제거는 변경이 커밋 및 통합되었는지 확인 후 별도로 실행한다. 스크립트는 삭제를 자동화하지 않는다.

테스트는 임시 Git 저장소에서 네 역할 worktree 생성 및 범위 검사와 원본 변경 보존을 확인한다.

```powershell
python -m unittest discover -s harness -p 'test_*.py'
```
