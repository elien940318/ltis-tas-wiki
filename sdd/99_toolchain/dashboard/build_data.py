"""진행 현황 대시보드의 데이터 파일을 만든다 (R-037).

요구사항 대장과 리팩토링 로드맵을 읽어 두 파일을 만든다.
  - requirements.json : 요구사항 한 건이 한 행
  - stages.json       : 로드맵 단계 한 개가 한 행
둘 다 {"rows": [...], "meta": [...]} 형식이다(대시보드의 파일 데이터 형식).

실행 (저장소 루트, 로컬에 Python이 없어도 된다. Git Bash는 MSYS_NO_PATHCONV=1):
  docker run --rm -v "$(pwd -W 2>/dev/null || pwd)":/repo -w /repo -e COMMIT=$(git rev-parse --short HEAD) \
    python:3-alpine python sdd/99_toolchain/dashboard/build_data.py

표준 라이브러리만 쓴다.
"""
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
LEDGER = os.path.join(ROOT, "sdd", "01_planning", "01_feature", "requirements.md")
ROADMAP = os.path.join(ROOT, "sdd", "02_plan", "03_architecture", "06-refactoring-roadmap.md")
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "out")

PRIORITY = {"🔴": "반드시", "🟠": "해야 함", "🟡": "여유"}
OPEN = ("확정", "접수", "진행")
REQ_ID = re.compile(r"R-\d{3}")
STAGE_TOKEN = re.compile(r"\d+(?:-\d+)?")
# 여러 단계에 걸친 요구사항의 단계별 완료: 상태 칸의 "3단계 완료", "3단계 몫 완료" (예: "진행 (3단계 완료)")
STAGE_DONE = re.compile(r"(\d+(?:-\d+)?)단계(?:\s*몫)?\s*완료")


def read(path):
    with open(path, encoding="utf-8") as f:
        return f.read().replace("\r\n", "\n")


def section(text, heading):
    """'## heading'으로 시작하는 절의 본문 (다음 '## ' 전까지)."""
    m = re.search(r"^## " + re.escape(heading) + r".*?$(.*?)(?=^## |\Z)", text, re.M | re.S)
    if not m:
        sys.exit("절을 찾지 못함: " + heading)
    return m.group(1)


def table_rows(body):
    """마크다운 표의 데이터 행을 셀 목록으로. 머리글과 구분선은 뺀다."""
    rows = []
    lines = [l for l in body.split("\n") if l.startswith("|")]
    for i, line in enumerate(lines):
        cells = [c.strip() for c in line.strip().strip("|").split("|")]
        if i == 0 or set("".join(cells)) <= set("-: "):
            continue
        rows.append(cells)
    return rows


def plain(s):
    """백틱·굵게 표시를 지운다."""
    return s.replace("`", "").replace("**", "").strip()


def empty_dash(s):
    s = plain(s)
    return "" if s == "" or s.startswith("—") else s


def doc_name(cell):
    """기록 칸 → 표시 이름. 'NN-topic.md' 경로는 'NN-topic', 다른 파일은 파일 이름, 경로가 아니면 칸의 글 그대로."""
    s = empty_dash(cell)
    if not s:
        return ""
    first = s.split(" ")[0]
    if "/" in first or first.endswith(".md"):
        base = os.path.basename(first)
        return base[:-3] if re.fullmatch(r"\d{2}-.+\.md", base) else base
    return s


def stage_order(stage):
    """'3', '3, 5', '6-1 (잠정)', '4 (제안)' → 정렬용 숫자. 숫자가 없으면 98."""
    m = STAGE_TOKEN.search(stage or "")
    if not m:
        return 98
    t = m.group(0)
    if "-" in t:
        a, b = t.split("-")
        return int(a) + int(b) / 2.0
    return int(t)


def stage_tokens(stage):
    return STAGE_TOKEN.findall(stage or "")


def parse_ledger(text):
    reqs = {}
    order = []

    def add(r):
        reqs[r["id"]] = r
        order.append(r["id"])

    # 1장 진행·예정: ID | 요구사항 | 분류 | 우선 | 출처 | 상태 | 로드맵 | 결정할 것 | 작업 문서
    for c in table_rows(section(text, "1. 진행·예정")):
        if not REQ_ID.fullmatch(c[0]):
            continue
        add({
            "id": c[0], "title": plain(c[1]), "category": plain(c[2]),
            "priority": PRIORITY.get(c[3].strip(), plain(c[3])),
            "source": plain(c[4]).split("(")[0].strip(),
            "status": plain(c[5]).split(" ")[0].split("(")[0].strip(),
            "doneStages": STAGE_DONE.findall(plain(c[5])),
            "stage": plain(c[6]), "stageOrder": stage_order(plain(c[6])),
            "decision": empty_dash(c[7]),
            "doc": doc_name(c[8]),
            "doneDate": "", "commit": "",
        })

    # 2장 완료: ID | 요구사항 | 분류 | 출처 | 완료일 | 커밋 | 기록
    for c in table_rows(section(text, "2. 완료")):
        if not REQ_ID.fullmatch(c[0]):
            continue
        commit = plain(c[5]).split(",")[0].strip()
        add({
            "id": c[0], "title": plain(c[1]), "category": plain(c[2]), "priority": "",
            "source": plain(c[3]).split("(")[0].strip(), "status": "완료",
            "stage": "", "stageOrder": 0, "decision": "",
            "doc": doc_name(c[6]), "doneDate": plain(c[4]),
            "commit": commit if re.fullmatch(r"[0-9a-f]{7,40}", commit) else "",
        })

    # 3장 보류·폐기·대체: ID | 요구사항 | 상태 | 날짜 | 이유
    for c in table_rows(section(text, "3. 보류·폐기·대체")):
        if not REQ_ID.fullmatch(c[0]):
            continue
        add({
            "id": c[0], "title": plain(c[1]), "category": "", "priority": "", "source": "",
            "status": plain(c[2]).split(" ")[0], "stage": "—", "stageOrder": 99, "decision": "",
            "doc": "", "doneDate": plain(c[3]), "commit": "",
        })

    return reqs, order


def parse_roadmap(text):
    """(단계 이름 목록 [(stage, name)], 진행 현황 표의 단계별 요구사항 {stage: [ids]})"""
    names = []
    for c in table_rows(section(text, "4. 개정 로드맵")):
        stage = plain(c[0])
        if not STAGE_TOKEN.fullmatch(stage):
            continue
        name = plain(c[1])
        name = re.sub(r"^\((선택|접수|검토)\)\s*", "", name)
        name = re.sub(r"\s*\([^)]*\)\s*$", "", name)
        names.append((stage, name))

    progress = {}
    last = None
    for c in table_rows(section(text, "진행 현황")):
        m = re.match(r"(\d+(?:-\d+)?)\.", plain(c[0]))
        stage = m.group(1) if m else last  # "(추가)" 행은 바로 앞 단계에 넣는다
        if stage is None:
            continue
        last = stage
        progress.setdefault(stage, [])
        progress[stage] += [i for i in REQ_ID.findall(c[1]) if i not in progress[stage]]
    return names, progress


def build_stages(names, progress, reqs, order):
    members = {s: list(ids) for s, ids in progress.items()}
    for rid in order:
        r = reqs[rid]
        if r["status"] not in OPEN:
            continue
        for t in stage_tokens(r["stage"]):
            members.setdefault(t, [])
            if rid not in members[t]:
                members[t].append(rid)

    # 끝난 요구사항의 단계: 진행 현황 표에서 처음 나온 단계
    for s, ids in progress.items():
        for rid in ids:
            if rid in reqs and reqs[rid]["status"] == "완료" and not reqs[rid]["stage"]:
                reqs[rid]["stage"] = s
                reqs[rid]["stageOrder"] = stage_order(s)

    rows = []
    for stage, name in names:
        ids = [i for i in members.get(stage, []) if i in reqs]

        def status_in(i):
            # 단계별 완료가 적힌 요구사항: 끝난 단계에서는 완료, 나머지 단계에서는 아직 시작 전(확정)으로 센다
            done_stages = reqs[i].get("doneStages", [])
            if not done_stages or reqs[i]["status"] not in OPEN:
                return reqs[i]["status"]
            return "완료" if stage in done_stages else "확정"

        sts = [status_in(i) for i in ids]
        done = sts.count("완료")
        if ids and done == len(ids):
            status = "완료"
        elif done or "진행" in sts:
            status = "진행"
        elif ids and all(s == "접수" for s in sts):
            status = "접수"
        else:
            status = "예정"
        nxt = ""
        if status == "진행":
            for i in ids:
                if status_in(i) != "완료":
                    nxt = i + " " + reqs[i]["title"]
                    break
        rows.append({
            "order": stage_order(stage), "stage": stage, "name": name, "status": status,
            "reqs": ", ".join(ids), "doneReqs": done, "totalReqs": len(ids), "next": nxt,
            "focus": "", "phase": "",
        })
    # 첫 문장의 "지금 단계": 진행 중인 첫 단계, 없으면(단계 사이) 끝나지 않은 첫 단계.
    # 2026-11-23 4단계가 끝나 진행 단계가 없어지자 첫 문장이 비었던 문제(—) 때문에 추가
    focus = next((r for r in rows if r["status"] == "진행"), None)
    if focus is None:
        focus = next((r for r in rows if r["status"] != "완료"), None)
    if focus is not None:
        focus["focus"] = "Y"
        focus["phase"] = "진행 중" if focus["status"] == "진행" else "시작 전"
        if not focus["next"]:
            for i in [x.strip() for x in focus["reqs"].split(",") if x.strip()]:
                ds = reqs[i].get("doneStages", [])
                done_here = reqs[i]["status"] == "완료" or (ds and reqs[i]["status"] in OPEN and focus["stage"] in ds)
                if not done_here:
                    focus["next"] = i + " " + reqs[i]["title"]
                    break
    return rows


def main():
    commit = os.environ.get("COMMIT", "").strip() or "알 수 없음"
    reqs, order = parse_ledger(read(LEDGER))
    names, progress = parse_roadmap(read(ROADMAP))
    stages = build_stages(names, progress, reqs, order)
    # doneStages는 단계 계산에만 쓰고 파일에는 넣지 않는다(대시보드 데이터 형식은 그대로)
    req_rows = [{k: v for k, v in reqs[i].items() if k != "doneStages"} for i in sorted(order)]

    os.makedirs(OUT, exist_ok=True)
    src_l = "sdd/01_planning/01_feature/requirements.md (커밋 " + commit + ")"
    src_r = "sdd/02_plan/03_architecture/06-refactoring-roadmap.md (커밋 " + commit + ")"
    tool = "sdd/99_toolchain/dashboard/build_data.py"
    with open(os.path.join(OUT, "requirements.json"), "w", encoding="utf-8") as f:
        json.dump({"rows": req_rows, "meta": [
            {"label": "원본", "value": src_l},
            {"label": "만든 방법", "value": tool + "가 대장의 1~3장 표를 읽어 만듦. 끝난 요구사항의 단계는 로드맵 진행 현황 표에서 가져옴"},
        ]}, f, ensure_ascii=False, indent=0)
    with open(os.path.join(OUT, "stages.json"), "w", encoding="utf-8") as f:
        json.dump({"rows": stages, "meta": [
            {"label": "원본", "value": src_r + ", " + src_l},
            {"label": "만든 방법", "value": tool + "가 로드맵 4장(단계 이름)·진행 현황 표와 대장 1장의 로드맵 칸으로 단계별 요구사항을 모음"},
        ]}, f, ensure_ascii=False, indent=0)

    counts = {}
    for r in req_rows:
        counts[r["status"]] = counts.get(r["status"], 0) + 1
    print("requirements:", len(req_rows), counts)
    for s in stages:
        print("stage %-4s %-4s %d/%d %s" % (s["stage"], s["status"], s["doneReqs"], s["totalReqs"], s["reqs"]))


if __name__ == "__main__":
    main()
