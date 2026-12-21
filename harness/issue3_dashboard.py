"""Build an offline, static report from sanitized #3 pilot evidence."""

import argparse
import datetime as dt
import html
import json
from pathlib import Path


ROOT = Path(__file__).resolve().parent.parent
DEFAULT_DIR = ROOT / "output" / "issue3-pilot"
METRICS = {
    "gpu_util_pct": "GPU 사용률 (%)",
    "vram_mib": "VRAM (MiB)",
    "host_ram_used_mib": "호스트 RAM (MiB)",
    "hermes_ram_mib": "Hermes RAM (MiB)",
    "ollama_ram_mib": "Ollama RAM (MiB)",
}


def escape(value):
    if value is None:
        return "미측정"
    if isinstance(value, (list, dict)):
        value = json.dumps(value, ensure_ascii=False, indent=2)
    if isinstance(value, float):
        value = f"{value:,.2f}"
    return html.escape(str(value), quote=True)


def load(path):
    if not path.exists():
        return None
    try:
        return json.loads(path.read_text(encoding="utf-8-sig"))
    except (OSError, ValueError) as err:
        return {"status": "읽기 실패", "file": path.name, "error": str(err)}


def table(headers, rows):
    header = "".join(f"<th scope='col'>{escape(h)}</th>" for h in headers)
    body = "".join("<tr>" + "".join(f"<td>{escape(v)}</td>" for v in row) + "</tr>" for row in rows)
    return f"<div class='scroll'><table><thead><tr>{header}</tr></thead><tbody>{body}</tbody></table></div>"


def details(title, value):
    return f"<details><summary>{escape(title)}</summary><pre>{escape(value)}</pre></details>"


def evidence_section(title, data):
    if data is None:
        return f"<section><h2>{escape(title)}</h2><p class='pending'>실행 근거가 아직 없습니다.</p></section>"
    if isinstance(data, dict):
        rows = [(key, value) for key, value in data.items() if not isinstance(value, (dict, list))]
        nested = "".join(details(key, value) for key, value in data.items() if isinstance(value, (list, dict)))
        return f"<section><h2>{escape(title)}</h2>{table(('항목', '결과'), rows) if rows else ''}{nested}</section>"
    return f"<section><h2>{escape(title)}</h2>{details('근거', data)}</section>"


def benchmark_section(data):
    if not isinstance(data, dict) or not isinstance(data.get("runs"), list):
        return evidence_section("병렬 실행 측정", data)
    runs = data['runs']
    overview = [(key, value) for key, value in data.items() if key != 'runs']
    summaries, role_rows, resources, logs = [], [], [], []
    for run in runs:
        concurrency = run.get('concurrency')
        roles = run.get('roles', [])
        valid_tokens = [role.get('total_tokens') for role in roles if isinstance(role.get('total_tokens'), (int, float))]
        completed = sum(role.get('completed') is True and role.get('exit_code') == 0 for role in roles)
        summaries.append((concurrency, run.get('elapsed_seconds'), completed, len(roles), sum(valid_tokens) if valid_tokens else None))
        for metric, label in METRICS.items():
            baseline = run.get('baseline', {}).get(metric)
            peak = run.get('peak', {}).get(metric)
            delta = peak - baseline if isinstance(baseline, (int, float)) and isinstance(peak, (int, float)) else None
            resources.append((concurrency, label, baseline, peak, delta))
        for role in roles:
            role_rows.append((concurrency, role.get('role'), role.get('seconds'), role.get('exit_code'), role.get('completed'), role.get('input_tokens'), role.get('output_tokens'), role.get('cache_read_tokens'), role.get('total_tokens'), role.get('api_calls')))
            logs.append(details(f"{concurrency}개 · {role.get('role')} — 실행 로그", {"response": role.get('response'), "usage": role.get('usage')}))
        logs.append(details(f"{concurrency}개 — 원시 하드웨어 표본", run.get('samples', [])))
    return (
        f"<section><h2>병렬 실행 측정</h2>{table(('설정', '값'), overview)}"
        "<p class='note'>동시 요청 수와 실제 모델 서버의 병렬 슬롯 수를 구별합니다. 완료 수는 모델 호출의 완료 여부이며 제품 검증 합격 수와 다릅니다.</p>"
        f"{table(('동시 요청', '벽시계 시간 (초)', '실행 완료', '기록 역할 수', '총 토큰'), summaries)}"
        f"<h3>GPU · VRAM · RAM 기준/최대치</h3>{table(('동시 요청', '자원', '기준', '최대', '증가량'), resources)}"
        f"<h3>역할별 실행 내역</h3>{table(('동시 요청', '역할', '시간 (초)', '종료 코드', '완료', '입력', '출력', '캐시 입력', '토큰 합계', '호출 수'), role_rows)}"
        f"<h3>실행 결과 및 샘플</h3>{''.join(logs)}</section>"
    )


def quality_section(data):
    if not isinstance(data, dict) or not isinstance(data.get('checks'), list):
        return evidence_section('제품 품질 검증', data)
    summary = data.get('summary', {})
    counts = table(('통과', '실패', '미실행'), [(summary.get('passed'), summary.get('failed'), summary.get('not_run'))])
    checks = table(('ID', '검증 기준', '판정', '근거'), [(check.get('id'), check.get('title'), check.get('status'), check.get('evidence')) for check in data['checks']])
    metadata = {key: value for key, value in data.items() if key != 'checks'}
    return f"<section><h2>제품 품질 검증</h2>{counts}{checks}<p class='note'>미실행 검사는 성공에 포함되지 않습니다.</p>{details('범위와 제한', metadata)}</section>"


def build(directory):
    evidence = {name: load(directory / f"{name}.json") for name in ('benchmark', 'quality', 'sync')}
    supplemental = ''.join(evidence_section(path.stem, load(path)) for path in sorted(directory.glob('*.json')) if path.stem not in evidence)
    updated = dt.datetime.now(dt.timezone.utc).astimezone().isoformat(timespec='seconds')
    return f"""<!doctype html>
<html lang='ko'><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>
<meta http-equiv='Content-Security-Policy' content="default-src 'none'; style-src 'unsafe-inline'; base-uri 'none'; form-action 'none'">
<title>#3 온실 목록 검증 · 로컬 에이전트 대시보드</title>
<style>
:root{{font-family:system-ui,sans-serif;color:#172a22;background:#f0f5f2;line-height:1.5}}
body{{max-width:1120px;margin:0 auto;padding:24px}}header,section{{background:#fff;border:1px solid #d1e1d6;padding:24px;margin-bottom:16px;border-radius:12px}}
header{{border-top:6px solid #16704a}}h1{{font-size:clamp(1.6rem,4vw,2.4rem);margin:0 0 8px}}h2{{font-size:1.4rem;margin-top:0}}h3{{margin-top:24px}}.scroll{{overflow:auto}}table{{width:100%;border-collapse:collapse;font-size:.92rem}}th,td{{padding:10px 12px;text-align:left;border-bottom:1px solid #e0e9e3;vertical-align:top;white-space:pre-wrap;overflow-wrap:anywhere}}th{{background:#e6f1ea;color:#174b35}}details{{margin-top:12px;border:1px solid #d5e2d8;border-radius:6px;padding:12px}}summary{{cursor:pointer;font-weight:650;color:#174b35}}pre{{overflow:auto;white-space:pre-wrap;overflow-wrap:anywhere;font-size:.85rem}}.pending{{color:#8a4600}}.note{{color:#4b5e54;font-size:.92rem}}a{{color:#176b4a}} @media(max-width:600px){{body{{padding:8px}}header,section{{padding:16px}}}}
</style></head><body><header><h1>온실 목록 검증 #3</h1><p>Hermes 로컬 실행 · 독립 역할별 실증 기록</p><p class='note'>생성 시각 {escape(updated)} · 파일 기반 스냅샷 · 새 근거 파일 생성 후 대시보드를 다시 빌드합니다.</p><p>기준: 외부 유료 모델 API 호출 0건. 전력 사용량은 별도이며 비용 총액을 보장하지 않습니다.</p></header>
{benchmark_section(evidence['benchmark'])}
{quality_section(evidence['quality'])}
{evidence_section('GitHub Projects / Hermes Kanban 동기화', evidence['sync'])}{supplemental}
</body></html>"""


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--evidence-dir', type=Path, default=DEFAULT_DIR)
    args = parser.parse_args()
    args.evidence_dir.mkdir(parents=True, exist_ok=True)
    output = args.evidence_dir / 'dashboard.html'
    output.write_text(build(args.evidence_dir), encoding='utf-8')
    print(output)


if __name__ == '__main__':
    main()
