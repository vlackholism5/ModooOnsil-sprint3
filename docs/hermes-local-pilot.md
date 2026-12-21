# Hermes 로컬 실증 운영 기록

## 범위

개인 #17과 초안 [PR #18](https://github.com/vlackholism5/ModooOnsil-sprint3/pull/18)을 기준으로 한다. 제품 CI는 [PR run](https://github.com/vlackholism5/ModooOnsil-sprint3/actions/runs/50736400962)에서 프론트 16초, 백엔드 53초에 성공했고, [하네스 run](https://github.com/vlackholism5/ModooOnsil-sprint3/actions/runs/50736400826)에서 계약 검증 6초 및 30일 아티팩트 업로드 성공을 확인했다. PR은 초안 상태이며, 개인 Projects #17은 In Progress에 연결했다. CLI의 project 권한은 여전히 미인증이다. 보드 연결은 로그인된 웹 UI에서 수행했다.

## 실행 환경

- Windows PC, RTX 4070 Ti 12GB VRAM, 물리 RAM 127.8GB, 32 논리 프로세서. Docker Linux 환경에는 약 62.7GB RAM이 보인다.
- Hermes Agent v1.0.8, 공식 stable 이미지 digest `sha256:9e2becbb852d515be0261ae813bffbfc5bd0389446e90e7518f93b4d58be90a0`.
- 컨테이너 `modoo-hermes`, 내부 Docker 네트워크 `modoo-hermes-local`, 영구 볼륨 `modoo-hermes-state`. 작업 PC의 소스·DB·GitHub 자격 증명은 아직 컨테이너에 마운트하지 않았다.
- 프로필 `planning`, `frontend`, `backend`, `qa`를 생성하고 각각 역할 지침 및 `custom` 모델 주소 `http://modoo-ollama:11434/v1`, `qwen3.5:4b`, context 길이 65536 설정을 기록했다.
- `modoo-ollama` 컨테이너와 `modoo-ollama-models` 볼륨을 생성했다. Ollama 이미지 digest `sha256:d77166071334b4e4f1047054cbf9492e444b2d34dcd4b4dea571ef3aeeed896d`; 모델 ID `d8b0f5e9760c`, Q4_K_M, 3.3GB. 모델 다운로드 및 네트워크 격리까지 102.4초. `ollama ps`에서 4.6GB, GPU 100% 오프로딩, context 65536을 확인했다. 해당 수치는 GPU 이용률이 아니라 모델 배치 비율이다.
- 모델 다운로드 이후 Ollama의 외부 bridge를 제거했다. 두 컨테이너는 내부 Docker 네트워크만 연결되며 포트 공개가 없다. 프라이빗 소스와 DB를 아직 마운트하지 않은 상태다.
- Hermes의 별도 실행 보드 `modoo-sprint3`를 생성했다. #17에 연결된 시범 카드 4개(기획 `t_fe4da3ad`, 프론트 `t_3bb75df5`, 백엔드 `t_45904681`, QA `t_e5c4a6d4`)는 실행 전 검증 때문에 blocked로 등록했다. 각 시범 카드는 180초 제한과 재시도 1회 실패 시 차단을 지정한다. 자동 GitHub 상태 동기화와 상주 디스패처는 아직 가동하지 않는다.
- 공식 [Hermes Docker 문서](https://hermesagent.com/docs/user-guide/docker)와 [로컬 모델 연동](https://hermesagent.com/docs/guides/local-ollama-setup)을 참고했다.

## 확인 및 모니터링

```powershell
docker ps --filter name=modoo-hermes
docker exec modoo-hermes hermes profile list
docker exec modoo-hermes hermes -p planning insights --days 7
docker exec modoo-hermes hermes kanban --board modoo-sprint3 stats
docker exec modoo-hermes hermes kanban --board modoo-sprint3 list
docker exec modoo-ollama ollama list
docker exec modoo-ollama ollama ps
docker stats --no-stream modoo-hermes modoo-ollama
nvidia-smi
gh pr checks 18 -R vlackholism5/ModooOnsil-sprint3
```

개별 Hermes 대화에서 `/usage`로 입력·출력 토큰, 비용, 실행 시간을 확인할 수 있다. 로컬 Ollama 사용 시 API 호출 과금은 0원이나 전력 및 하드웨어 자원 사용은 발생한다. 컨텍스트 길이는 모델의 최대 입력 규모이며 작업당 사용량과 동일하지 않다. Codex 세션의 실제 사용 토큰은 이번 실행 환경에서 확인할 수 없어 추정값을 실제값으로 기록하지 않는다.

설치된 Hermes 버전의 `--usage-file` 옵션은 모델 호출 횟수와 토큰 수를 JSON으로 남긴다. 시범 프로필은 `agent.max_turns=3`으로 제한한다. 예시 명령은 컨테이너의 영구 볼륨 내부에 측정값을 기록한다.

```powershell
docker exec modoo-hermes hermes -p planning -z 'Draft two acceptance criteria for a sample login screen. Return only two bullets.' --usage-file /opt/data/planning-pilot-usage.json
docker exec modoo-hermes cat /opt/data/planning-pilot-usage.json
```

## 시범 운영 예산 (초기 계획값)

| 작업 규모 | 에이전트당 입력+출력 예상 | 역할 4개 합계 | 예상 시간 |
|---|---:|---:|---:|
| 짧은 검토·분류 | 2~10천 | 8~40천 | 2~15분 |
| 명세 및 코드 변경 | 10~50천 | 40~200천 | 15~90분 |
| 통합 테스트/장기 작업 | 20~100천 | 80~400천 | 30~180분 |

표는 예산 편성을 위한 임시 범위다. 모델의 도구 호출 반복, 입력 문서량, GPU/CPU offload, 캐시, 동시성에 따라 실제값이 크게 달라진다. 우선 모델 호출 1개, 짧은 과제 1개를 실행해 실제 token/s와 성공 여부를 기록하고, 이후 두 역할 병렬화를 비교한다. 과제마다 issue·role·model·elapsed seconds·input/output tokens·retries·test result·비용 단위를 기록한다. 모델 호출 비용이 0원이라는 사실은 개발 품질을 보장하지 않는다.

## 실측 결과와 품질 판정

| 작업 | 시간 | 입력 | 출력 | 캐시 입력 | 모델 호출 | 결과 |
|---|---:|---:|---:|---:|---:|---|
| 기획 기본 수용 기준 (cold) | 75.6초 | 12,142 | 100 | 0 | 1 | 실행 성공, 품질 보류: localStorage 및 3초 SLA 임의 제안 |
| 기획 승인 계약 적용 (warm) | 3.5초 | 12,179 | 74 | 11,118 | 1 | 두 기준 생성, 응답 표현의 모호함은 리뷰 필요 |
| QA terminal 도구 실증 (warm) | 4.2초 | 7,954 | 65 | 3,940 | 2 | 도구 호출 1회, 관찰 출력 4, 예상 결과 일치 |
| 합계 | 83.3초 | 32,275 | 239 | 15,058 | 4 | 총 32,514토큰 |

입력 토큰은 캐시 포함 Hermes `--usage-file`의 수치다. 비용 필드는 0.0 USD이고 pricing status는 unknown으로 기록됐다. 로컬 전용 endpoint라 외부 모델 제공자 과금은 없으며 전력 비용은 측정하지 않았다. 첫 호출의 높은 시간과 후속 호출의 차이는 모델 초기 로딩 및 프롬프트 캐시 영향을 포함한다. 같은 입력 조건의 반복 벤치마크가 아니므로 순수 모델 처리속도 비교로 해석하지 않는다.

QA `insights`의 terminal 1회 호출 및 결과를 검증했다. 전체 제품 구현, 4개 프로필 동시 실행, GitHub 동기화 및 코드 변경 품질 평가는 아직 수행하지 않았으므로 100점 평가표 총점은 미산정이다. 4B 모델은 짧은 명세 초안과 간단한 도구 실증에 사용하고 사용자 승인 계약 및 독립 리뷰를 필수로 유지한다. 역할별 실제 작업은 별도 격리 worktree 연결 후 #3 또는 #15 작은 이슈에서 검증한다.
