import argparse
import concurrent.futures
import ctypes
import datetime
import json
import pathlib
import re
import subprocess
import threading
import time

ROOT = pathlib.Path(__file__).resolve().parents[1]
OUT = ROOT / "output" / "issue3-pilot" / "benchmark.json"
ROLES = ("planning", "frontend", "backend", "qa")
QUESTIONS = {
    "planning": "Identify acceptance criteria and any missing decisions for greenhouse list and search.",
    "frontend": "Review the React list, search request timing, font and accessibility behavior.",
    "backend": "Review the greenhouse API authorization, filtering, pagination and error behavior.",
    "qa": "Identify concrete regression checks and distinguish observed code facts from tests not run.",
}
FILES = [
    "frontend/src/components/Greenhouses.tsx",
    "frontend/src/api/client.ts",
    "backend/src/main/java/kr/swdl/modooonsil/greenhouse/controller/GreenhouseRestController.java",
]


def run(args, timeout=240):
    return subprocess.run(args, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=timeout)


def now():
    return datetime.datetime.now(datetime.timezone.utc).isoformat()


def output(args):
    result = run(args, timeout=15)
    if result.returncode:
        raise RuntimeError(result.stderr[:200])
    return result.stdout.strip()


def memory():
    class Memory(ctypes.Structure):
        _fields_ = [("length", ctypes.c_ulong), ("load", ctypes.c_ulong)] + [
            (name, ctypes.c_ulonglong) for name in ("total", "available", "page", "available_page", "virtual", "available_virtual", "extended")
        ]
    detail = Memory()
    detail.length = ctypes.sizeof(detail)
    if not ctypes.windll.kernel32.GlobalMemoryStatusEx(ctypes.byref(detail)):
        raise OSError("GlobalMemoryStatusEx failed")
    return round((detail.total - detail.available) / 1048576, 1)


def mib(s):
    num, unit = re.fullmatch(r"([\d.]+)([A-Za-z]+)", s).groups()
    return round(float(num) * {"B":1/1048576,"KiB":1/1024,"MiB":1,"GiB":1024,"TiB":1048576}[unit], 2)


def sample(begin):
    row = {"elapsed_seconds": round(time.monotonic()-begin, 2), "host_ram_used_mib": memory()}
    gpu = output(["nvidia-smi", "--query-gpu=utilization.gpu,memory.used,memory.total", "--format=csv,noheader,nounits"]).splitlines()[0].split(",")
    row.update(gpu_util_pct=int(gpu[0]), vram_mib=int(gpu[1]), vram_total_mib=int(gpu[2]))
    stats = output(["docker", "stats", "--no-stream", "--format", "{{.Name}} {{.MemUsage}}", "modoo-hermes", "modoo-ollama"])
    for line in stats.splitlines():
        name, used = line.split()[:2]
        row[name.removeprefix("modoo-")+"_ram_mib"] = mib(used)
    return row


def task(scenario, role, base):
    prompt = ("Read-only #3 pilot. " + QUESTIONS[role] + " Return at most four bullet points with file evidence and test limitations. "
              "Do not modify files, invent policy, use external services, or claim tests ran. Product snapshot follows:\n" +
              "\n".join(f"FILE {name}\n{(base/name).read_text(encoding='utf-8')}" for name in FILES))
    usagepath = f"/opt/data/issue3-{scenario}-{role}-{int(time.time_ns())}.json"
    begin = time.monotonic()
    try:
        result = run(["docker","exec","modoo-hermes","hermes","-p",role,"--reasoning","none","--oneshot",prompt,"--usage-file",usagepath])
        try:
            usage = json.loads(output(["docker","exec","modoo-hermes","cat",usagepath]))
        except (ValueError,RuntimeError):
            usage = {}
        row = {"role":role,"seconds":round(time.monotonic()-begin,2),"exit_code":result.returncode,"response": result.stdout.strip()[:12000],"stderr":result.stderr[:1000],"usage":usage}
        row.update({key:usage.get(key) for key in ("input_tokens","output_tokens","cache_read_tokens","total_tokens","api_calls","completed")})
        return row
    except subprocess.TimeoutExpired:
        return {"role":role,"seconds":round(time.monotonic()-begin,2),"exit_code":124,"completed":False,"response":"Timeout; inference process may still be active."}


def save(evidence):
    OUT.parent.mkdir(parents=True, exist_ok=True)
    tmp = OUT.with_suffix(".tmp")
    tmp.write_text(json.dumps(evidence,ensure_ascii=False,indent=2),encoding="utf-8")
    tmp.replace(OUT)


def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--snapshot",type=pathlib.Path,required=True)
    args=parser.parse_args()
    network=output(["docker","network","inspect","modoo-hermes-local","--format","{{.Internal}}"])
    if network != "true":
        raise RuntimeError("Expected internal-only Docker network")
    for container in ("modoo-hermes", "modoo-ollama"):
        nets=json.loads(output(["docker","inspect",container,"--format","{{json .NetworkSettings.Networks}}"]))
        if set(nets)!={"modoo-hermes-local"}:
            raise RuntimeError("Unexpected network attachment")
    for role in ROLES:
        if output(["docker","exec","modoo-hermes","hermes","-p",role,"config","get","model.base_url"])!="http://modoo-ollama:11434/v1":
            raise RuntimeError("Unexpected provider endpoint")
    evidence={"started_at":now(),"model":"qwen3.5:4b","network_internal":True,"ollama_parallel_slots":1,"snapshot":str(args.snapshot),"runs":[]}
    save(evidence)
    for concurrency in (1,2,4):
        begin=time.monotonic()
        baseline=sample(begin)
        samples=[baseline]
        stop=threading.Event()
        def monitor():
            while not stop.wait(1):
                try: samples.append(sample(begin))
                except Exception as exc: samples.append({"elapsed_seconds":round(time.monotonic()-begin,2),"error":str(exc)})
        thread=threading.Thread(target=monitor,daemon=True)
        thread.start()
        with concurrent.futures.ThreadPoolExecutor(max_workers=concurrency) as pool:
            jobs=[pool.submit(task,concurrency,role,args.snapshot / ('3-' + role)) for role in ROLES[:concurrency]]
            roles=[job.result() for job in jobs]
        stop.set()
        thread.join()
        valid=[s for s in samples if "gpu_util_pct" in s]
        peak={key:max(s[key] for s in valid) for key in baseline if key!="elapsed_seconds"}
        evidence["runs"].append({"concurrency":concurrency,"elapsed_seconds":round(time.monotonic()-begin,2),"baseline":baseline,"peak":peak,"samples":samples,"roles":roles})
        save(evidence)
        print(f"{concurrency}: {evidence['runs'][-1]['elapsed_seconds']}s",flush=True)
        if any(role["exit_code"]==124 for role in roles): break
    evidence["finished_at"]=now()
    save(evidence)


if __name__=="__main__":
    main()

