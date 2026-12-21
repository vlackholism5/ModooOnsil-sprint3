"""Local-only model scheduler microbenchmark, independent of the Hermes role pilot."""
import concurrent.futures
import json
import pathlib
import threading
import time

import benchmark_issue3 as b

NAME = "modoo-ollama-capacity"
OUT = b.OUT.with_name("scheduler-capacity.json")
IMAGE = "ollama/ollama@sha256:d77166071334b4e4f1047054cbf9492e444b2d34dcd4b4dea571ef3aeeed896d"
BODY = {"model":"qwen3.5:4b","prompt":"Return five concrete acceptance criteria for a greenhouse list page with pagination and authenticated filtering. Do not invent policy. Use concise bullets.","stream":False,"options":{"num_ctx":8192,"num_predict":200,"temperature":0}}
CLIENT = """import json,sys,urllib.request
data=json.dumps(json.loads(sys.argv[1])).encode()
req=urllib.request.Request('http://modoo-ollama-capacity:11434/api/generate',data,{'Content-Type':'application/json'})
r=json.load(urllib.request.urlopen(req,timeout=180))
print(json.dumps({k:r.get(k) for k in ['model','done','done_reason','total_duration','load_duration','prompt_eval_count','prompt_eval_duration','eval_count','eval_duration']}))"""


def req():
    start = time.monotonic()
    proc = b.run(["docker","exec","modoo-hermes","python","-c",CLIENT,json.dumps(BODY)],timeout=200)
    if proc.returncode:
        return {"seconds":round(time.monotonic()-start,2),"error":proc.stderr[:800]}
    return {"seconds":round(time.monotonic()-start,2),**json.loads(proc.stdout)}


def sample(start):
    row={"elapsed_seconds":round(time.monotonic()-start,2),"host_ram_used_mib":b.memory()}
    gpu=b.output(["nvidia-smi","--query-gpu=utilization.gpu,memory.used,memory.total","--format=csv,noheader,nounits"]).splitlines()[0].split(",")
    row.update(gpu_util_pct=int(gpu[0]),vram_mib=int(gpu[1]),vram_total_mib=int(gpu[2]))
    stats=b.output(["docker","stats","--no-stream","--format","{{.Name}} {{.MemUsage}}","modoo-hermes",NAME])
    for line in stats.splitlines():
        name,used=line.split()[:2]
        row["hermes_ram_mib" if name=="modoo-hermes" else "ollama_ram_mib"]=b.mib(used)
    return row


def main():
    report={"started_at":b.now(),"model":"qwen3.5:4b","context":8192,"note":"Direct local API only; identical short prompt per request, warm-up outside measured window, not a Hermes agent test.","runs":[]}
    if b.output(["docker","network","inspect","modoo-hermes-local","--format","{{.Internal}}"])!="true":
        raise RuntimeError("Expected internal network")
    existing=b.output(["docker","ps","-aq","--filter","name=^/"+NAME+"$"])
    if existing:
        raise RuntimeError("Capacity container name already exists")
    b.output(["docker","stop","modoo-ollama"])
    try:
        for slots in (1,2,4):
            b.output(["docker","run","-d","--name",NAME,"--gpus","all","--network","modoo-hermes-local","--mount","source=modoo-ollama-models,target=/mnt/model-store,readonly","-e","OLLAMA_MODELS=/mnt/model-store/models","-e",f"OLLAMA_NUM_PARALLEL={slots}","-e","OLLAMA_CONTEXT_LENGTH=8192","-e","OLLAMA_MAX_LOADED_MODELS=1","-e","OLLAMA_FLASH_ATTENTION=1","-e","OLLAMA_KV_CACHE_TYPE=q8_0",IMAGE])
            try:
                time.sleep(3)
                warmup=req()
                start=time.monotonic()
                before=sample(start)
                samples=[before]
                stop=threading.Event()
                def monitor():
                    while not stop.wait(.5):
                        try: samples.append(sample(start))
                        except Exception as exc: samples.append({"error":str(exc)})
                t=threading.Thread(target=monitor,daemon=True)
                t.start()
                with concurrent.futures.ThreadPoolExecutor(max_workers=slots) as pool:
                    requests=list(pool.map(lambda _: req(),range(slots)))
                stop.set()
                t.join()
                valid=[x for x in samples if "gpu_util_pct" in x]
                report["runs"].append({"parallel_slots":slots,"elapsed_seconds":round(time.monotonic()-start,2),"warmup":warmup,"requests":requests,"baseline":before,"peak":{k:max(s[k] for s in valid) for k in before if k!="elapsed_seconds"},"samples":samples})
                OUT.write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding="utf-8")
                print(slots,report["runs"][-1]["elapsed_seconds"],flush=True)
            finally:
                b.output(["docker","rm","-f",NAME])
    finally:
        b.output(["docker","start","modoo-ollama"])
    report["finished_at"]=b.now()
    OUT.write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding="utf-8")


if __name__=="__main__":
    main()
