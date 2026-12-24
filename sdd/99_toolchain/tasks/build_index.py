"""작업 목록(sdd/02_plan/README.md)을 만들고 sdd 문서 체계 규칙을 검사한다 (R-047).

규칙은 sdd/README.md "문서 체계"에 있다.
  - 작업 기록은 02_plan·03_build·04_verify의 <섹션>/NN-<topic>.md
  - NN은 sdd 전체에서 하나로 세는 일련번호(섹션별로 세지 않음). 99 다음은 세 자리(100, R-100)
  - 같은 작업은 세 폴더에서 같은 섹션, 같은 이름
  - 헤더 표: 요구사항(세 폴더), 상태(02_plan), 이후 변경(02_plan·03_build에 같은 내용)
  - 기준 문서(헤더 '문서 성격 | 기준 문서')는 02_plan에만 있다

실행 (저장소 루트, 로컬에 Python이 없어도 된다. Git Bash는 MSYS_NO_PATHCONV=1):
  docker run --rm -v "$(pwd -W 2>/dev/null || pwd)":/repo -w /repo python:3-alpine \
    python sdd/99_toolchain/tasks/build_index.py           # 목록을 다시 만든다
  ... build_index.py --check                                # 고치지 않고 검사만 (커밋 전)

규칙 위반이 있거나(--check에서는) 목록이 최신이 아니면 exit 1. 표준 라이브러리만 쓴다.
"""
import glob
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
SDD = os.path.join(ROOT, "sdd")
FOLDERS = ("02_plan", "03_build", "04_verify")
INDEX = os.path.join(SDD, "02_plan", "README.md")
NAME = re.compile(r"^(\d{2,3})-[a-z0-9]+(?:-[a-z0-9]+)*\.md$")
REQ = re.compile(r"R-\d{3}(?:~R-\d{3})?")
TASK_REF = re.compile(r"\b(\d{2,3})-[a-z0-9]+(?:-[a-z0-9]+)*")


def read(path):
    with open(path, encoding="utf-8") as f:
        return f.read().replace("\r\n", "\n")


def header(text):
    """맨 위 '| 항목 | 내용 |' 표 → {행 이름: 값}. 첫 '## ' 절 전까지만 본다."""
    rows = {}
    for line in text.split("\n"):
        if line.startswith("## "):
            break
        if not line.startswith("|"):
            continue
        cells = [c.strip() for c in line.strip().strip("|").split("|")]
        if len(cells) < 2 or set("".join(cells)) <= set("-: ") or cells[0] == "항목":
            continue
        rows[cells[0]] = "|".join(cells[1:]).strip()
    return rows


def title(text):
    first = text.split("\n", 1)[0]
    m = re.match(r"^#\s*\d{2,3}\.\s*(.*?)(?:\s+—\s+(?:실행 계획|구현 기록|검증 기록))?\s*$", first)
    return m.group(1) if m else first.lstrip("# ")


def collect():
    """{(번호, 이름): {폴더: {section, path, header, title}}}"""
    tasks = {}
    for folder in FOLDERS:
        for path in sorted(glob.glob(os.path.join(SDD, folder, "*", "*.md"))):
            base = os.path.basename(path)
            m = NAME.match(base)
            if not m:
                continue
            text = read(path)
            tasks.setdefault((m.group(1), base[:-3]), {})[folder] = {
                "section": os.path.basename(os.path.dirname(path)),
                "path": os.path.relpath(path, SDD).replace(os.sep, "/"),
                "header": header(text),
                "title": title(text),
            }
    return tasks


def task_key(item):
    """번호를 숫자로 정렬한다(문자열이면 '100'이 '99'보다 앞에 온다)"""
    (num, name), _ = item
    return (int(num), name)


def is_living(docs):
    return "기준 문서" in docs.get("02_plan", {}).get("header", {}).get("문서 성격", "")


def later_refs(value):
    return sorted(set(TASK_REF.findall(value or "")), key=int)


def check(tasks):
    errors = []
    names_by_num = {}
    for (num, name) in tasks:
        names_by_num.setdefault(num, []).append(name)
    for num, names in sorted(names_by_num.items(), key=lambda kv: int(kv[0])):
        if len(names) > 1:
            errors.append("번호 %s: 작업 여러 개가 씀 (%s)" % (num, ", ".join(names)))

    nums = set(names_by_num)
    for (num, name), docs in sorted(tasks.items(), key=task_key):
        sections = set(d["section"] for d in docs.values())
        if len(sections) > 1:
            errors.append("%s: 폴더마다 섹션이 다름 %s" % (name, sorted("%s/%s" % (f, d["section"]) for f, d in docs.items())))
        if "02_plan" not in docs:
            errors.append("%s: 02_plan 문서가 없음 (%s)" % (name, ", ".join(sorted(docs))))
            continue
        plan = docs["02_plan"]["header"]
        if is_living(docs):
            if set(docs) - {"02_plan"}:
                errors.append("%s: 기준 문서인데 03_build·04_verify가 있음" % name)
            continue
        for folder, d in docs.items():
            if not REQ.search(d["header"].get("요구사항", "")):
                errors.append("%s: 헤더에 요구사항(R-NNN) 행이 없음" % d["path"])
        status = plan.get("상태", "")
        if not status:
            errors.append("%s: 헤더에 상태 행이 없음" % docs["02_plan"]["path"])
        if status.split(" ")[0].strip("*") == "완료":
            for folder in ("03_build", "04_verify"):
                if folder not in docs:
                    errors.append("%s: 완료인데 %s 문서가 없음" % (name, folder))
        refs = later_refs(plan.get("이후 변경"))
        if "03_build" in docs:
            build_refs = later_refs(docs["03_build"]["header"].get("이후 변경"))
            if refs != build_refs:
                errors.append("%s: 이후 변경이 02_plan(%s)과 03_build(%s)에서 다름" % (name, ", ".join(refs) or "없음", ", ".join(build_refs) or "없음"))
        for r in refs:
            if r not in nums:
                errors.append("%s: 이후 변경의 %s 작업이 없음" % (name, r))
            elif int(r) <= int(num):
                errors.append("%s: 이후 변경의 %s가 앞 번호임" % (name, r))
    return errors


def link(label, docs, folder):
    if folder not in docs:
        return None
    rel = docs[folder]["path"]
    target = rel[len("02_plan/"):] if folder == "02_plan" else "../" + rel
    return "[%s](%s)" % (label, target)


def render(tasks):
    nums = sorted(set(num for num, _ in tasks), key=int)
    nxt = "%02d" % (int(nums[-1]) + 1) if nums else "01"
    out = [
        "# 작업 목록",
        "",
        "> 이 파일은 `sdd/99_toolchain/tasks/build_index.py`가 만든다. 직접 고치지 않는다. 규칙은 `sdd/README.md` \"문서 체계\".",
        "",
        "- 다음 작업 번호: **%s**" % nxt,
        "- 번호는 섹션과 상관없는 sdd 전체 일련번호다. 섹션 폴더 안의 번호 공백은 다른 섹션이 쓴 번호다.",
        "- 작업 기록은 작업이 끝난 시점의 기록이다. \"이후 변경\"에 번호가 있으면 그 작업이 결과를 바꿨다. 지금 상태는 `01_planning`을 본다.",
        "",
        "| 번호 | 섹션 | 작업 | 요구사항 | 상태 | 이후 변경 | 기록 |",
        "|---|---|---|---|---|---|---|",
    ]
    for (num, name), docs in sorted(tasks.items(), key=task_key):
        main = docs.get("02_plan") or next(iter(docs.values()))
        h = main["header"]
        if is_living(docs):
            status = "기준 문서"
        else:
            status = h.get("상태", "").split(" ")[0].strip("*") or "—"
        reqs = ", ".join(REQ.findall(h.get("요구사항", ""))) or "—"
        later = ", ".join(later_refs(h.get("이후 변경"))) or "—"
        links = " · ".join(x for x in (link("계획", docs, "02_plan"), link("구현", docs, "03_build"), link("검증", docs, "04_verify")) if x)
        out.append("| %s | %s | %s | %s | %s | %s | %s |" % (num, main["section"], main["title"].replace("|", "/"), reqs, status, later, links))
    return "\n".join(out) + "\n"


def main():
    check_only = "--check" in sys.argv[1:]
    tasks = collect()
    errors = check(tasks)
    content = render(tasks)
    current = read(INDEX) if os.path.exists(INDEX) else None

    if check_only:
        if current != content:
            errors.append("02_plan/README.md가 최신이 아님: build_index.py를 --check 없이 실행해 다시 만든다")
    elif current != content:
        with open(INDEX, "w", encoding="utf-8", newline="\n") as f:
            f.write(content)
        print("다시 만듦: sdd/02_plan/README.md")
    else:
        print("바뀐 것 없음: sdd/02_plan/README.md")

    print("작업 %d개, 다음 번호 %s" % (len(tasks), content.split("**")[1]))
    for e in errors:
        print("규칙 위반:", e)
    if errors:
        sys.exit(1)
    print("OK")


if __name__ == "__main__":
    main()
