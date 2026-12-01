"""작업 목록(sdd/02_plan/README.md)을 만들고 sdd 문서 체계 규칙을 검사한다 (R-047, R-059).

규칙은 sdd/README.md "문서 체계"에 있다.
  - 작업 기록은 02_plan·03_build·04_verify의 <섹션>/NN-<topic>.md
  - NN은 sdd 전체에서 하나로 세는 일련번호(섹션별로 세지 않음)
  - 같은 작업은 세 폴더에서 같은 섹션, 같은 이름
  - 헤더 표: 요구사항(세 폴더), 상태(02_plan), 이후 변경(02_plan·03_build에 같은 내용)
  - 기준 문서(헤더 '문서 성격 | 기준 문서')는 02_plan에만 있다
  - 61번 작업부터: 02_plan '## 완료 기준'의 AC 표(R-NNN-ACn), 04_verify '## AC 판정'의 AC별 판정 (R-059)

실행 (저장소 루트, 로컬에 Python이 없어도 된다. Git Bash는 MSYS_NO_PATHCONV=1):
  docker run --rm -v "$(pwd -W 2>/dev/null || pwd)":/repo -w /repo python:3-alpine \
    python sdd/99_toolchain/tasks/build_index.py           # 목록을 다시 만든다
  ... build_index.py --check                                # 고치지 않고 검사만 (커밋 전)
  ... python sdd/99_toolchain/tasks/test_build_index.py     # 이 스크립트의 단위 테스트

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
NAME = re.compile(r"^(\d{2})-[a-z0-9]+(?:-[a-z0-9]+)*\.md$")
REQ = re.compile(r"R-\d{3}(?:~R-\d{3})?")
TASK_REF = re.compile(r"\b(\d{2})-[a-z0-9]+(?:-[a-z0-9]+)*")

# R-059: 수용조건(AC) ID. 이 번호부터의 작업에 적용한다(앞 작업 기록은 고치지 않는다, R-047).
AC_FROM = 61
AC_ID = re.compile(r"^(R-\d{3})-AC[1-9]\d*$")
AC_PLAN_SECTION = "완료 기준"
AC_VERIFY_SECTION = "AC 판정"
VERDICTS = ("통과", "실패", "미구현", "제외")
OPEN_VERDICTS = ("실패", "미구현")
EMPTY = ("", "—", "-")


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


def split_row(line):
    """표 한 줄 → 칸 목록. 칸 안의 '\\|'는 나누지 않는다."""
    body = line.strip()
    if body.startswith("|"):
        body = body[1:]
    if body.endswith("|") and not body.endswith("\\|"):
        body = body[:-1]
    return [c.strip().replace("\\|", "|") for c in re.split(r"(?<!\\)\|", body)]


def ac_table(text, section):
    """'## <section>' 절 안에서 첫 칸 제목이 'AC'인 첫 표의 데이터 행 목록. 절이나 표가 없으면 None."""
    lines = text.split("\n")
    start = None
    for i, line in enumerate(lines):
        if line.startswith("## ") and line[3:].strip().startswith(section):
            start = i + 1
            break
    if start is None:
        return None
    rows = None
    for line in lines[start:]:
        if line.startswith("## "):
            break
        if rows is None:
            if line.startswith("|") and split_row(line)[0] == "AC":
                rows = []
            continue
        if not line.startswith("|"):
            break
        cells = split_row(line)
        if set("".join(cells)) <= set("-: "):
            continue
        rows.append(cells)
    return rows


def title(text):
    first = text.split("\n", 1)[0]
    m = re.match(r"^#\s*\d{2}\.\s*(.*?)(?:\s+—\s+(?:실행 계획|구현 기록|검증 기록))?\s*$", first)
    return m.group(1) if m else first.lstrip("# ")


def collect(sdd=SDD):
    """{(번호, 이름): {폴더: {section, path, header, title, ac}}}"""
    tasks = {}
    for folder in FOLDERS:
        for path in sorted(glob.glob(os.path.join(sdd, folder, "*", "*.md"))):
            base = os.path.basename(path)
            m = NAME.match(base)
            if not m:
                continue
            text = read(path)
            section = {"02_plan": AC_PLAN_SECTION, "04_verify": AC_VERIFY_SECTION}.get(folder)
            tasks.setdefault((m.group(1), base[:-3]), {})[folder] = {
                "section": os.path.basename(os.path.dirname(path)),
                "path": os.path.relpath(path, sdd).replace(os.sep, "/"),
                "header": header(text),
                "title": title(text),
                "ac": ac_table(text, section) if section else None,
            }
    return tasks


def is_living(docs):
    return "기준 문서" in docs.get("02_plan", {}).get("header", {}).get("문서 성격", "")


def later_refs(value):
    return sorted(set(TASK_REF.findall(value or "")))


def req_set(value):
    """헤더 요구사항 값 → R-NNN 집합. 'R-010~R-035'는 펼친다."""
    out = set()
    for m in REQ.findall(value or ""):
        if "~" in m:
            a, b = (int(x[2:]) for x in m.split("~"))
            out.update("R-%03d" % n for n in range(a, b + 1))
        else:
            out.add(m)
    return out


def needs_ac(num, docs):
    return int(num) >= AC_FROM and not is_living(docs)


def status_word(plan_header):
    return plan_header.get("상태", "").split(" ")[0].strip("*")


def check_ac(num, name, docs, owners, errors):
    """R-059 규칙. owners: {AC ID: 정의한 작업 이름} (작업 사이 중복 검사용)."""
    plan = docs["02_plan"]
    rows = plan["ac"]
    if not rows:
        errors.append("%s: '## %s'에 AC 표가 없음 (%d번부터 필수, `| AC | 수용조건 | 확인 방법 |`)" % (plan["path"], AC_PLAN_SECTION, AC_FROM))
        return
    reqs = req_set(plan["header"].get("요구사항"))
    planned = []
    for cells in rows:
        ac = cells[0]
        m = AC_ID.match(ac)
        if not m:
            errors.append("%s: AC ID 형식이 틀림 '%s' (R-NNN-ACn)" % (plan["path"], ac))
            continue
        if m.group(1) not in reqs:
            errors.append("%s: %s의 요구사항 %s가 헤더 요구사항에 없음" % (plan["path"], ac, m.group(1)))
        if len(cells) < 2 or cells[1] in EMPTY:
            errors.append("%s: %s의 수용조건이 비어 있음" % (plan["path"], ac))
        if ac in planned:
            errors.append("%s: %s를 두 번 정의함" % (plan["path"], ac))
            continue
        if ac in owners and owners[ac] != name:
            errors.append("%s: %s는 %s에서 이미 정의함 (다음 번호를 쓴다)" % (plan["path"], ac, owners[ac]))
        owners.setdefault(ac, name)
        planned.append(ac)

    if "04_verify" not in docs:
        return
    verify = docs["04_verify"]
    vrows = verify["ac"]
    if vrows is None:
        errors.append("%s: '## %s' 표가 없음 (%d번부터 필수, `| AC | 판정 | 증거 |`)" % (verify["path"], AC_VERIFY_SECTION, AC_FROM))
        return
    done = status_word(plan["header"]) == "완료"
    judged = []
    for cells in vrows:
        ac = cells[0]
        if ac in judged:
            errors.append("%s: %s를 두 번 판정함" % (verify["path"], ac))
            continue
        judged.append(ac)
        if ac not in planned:
            errors.append("%s: %s는 02_plan에 없는 AC" % (verify["path"], ac))
            continue
        verdict = cells[1] if len(cells) > 1 else ""
        evidence = cells[2] if len(cells) > 2 else ""
        if verdict not in VERDICTS:
            errors.append("%s: %s의 판정 '%s'가 %s 중 하나가 아님" % (verify["path"], ac, verdict, "·".join(VERDICTS)))
        elif done and verdict in OPEN_VERDICTS:
            errors.append("%s: 완료인데 %s가 %s" % (verify["path"], ac, verdict))
        if evidence in EMPTY:
            errors.append("%s: %s의 증거가 비어 있음" % (verify["path"], ac))
    for ac in planned:
        if ac not in judged:
            errors.append("%s: %s의 판정이 없음" % (verify["path"], ac))


def check(tasks):
    errors = []
    names_by_num = {}
    for (num, name) in tasks:
        names_by_num.setdefault(num, []).append(name)
    for num, names in sorted(names_by_num.items()):
        if len(names) > 1:
            errors.append("번호 %s: 작업 여러 개가 씀 (%s)" % (num, ", ".join(names)))

    nums = set(names_by_num)
    owners = {}
    for (num, name), docs in sorted(tasks.items()):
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
        if status_word(plan) == "완료":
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
            elif r <= num:
                errors.append("%s: 이후 변경의 %s가 앞 번호임" % (name, r))
        if needs_ac(num, docs):
            check_ac(num, name, docs, owners, errors)
    return errors


def ac_summary(num, docs):
    """작업 목록의 AC 칸: 판정 뒤 '통과 n/m'(제외가 있으면 함께), 판정 전 'm개', 대상 아니면 '—'."""
    if not needs_ac(num, docs) or "02_plan" not in docs:
        return "—"
    planned = [c[0] for c in (docs["02_plan"]["ac"] or []) if AC_ID.match(c[0])]
    if not planned:
        return "—"
    vrows = docs.get("04_verify", {}).get("ac")
    if not vrows:
        return "%d개" % len(planned)
    verdicts = {c[0]: (c[1] if len(c) > 1 else "") for c in vrows}
    passed = sum(1 for ac in planned if verdicts.get(ac) == "통과")
    excluded = sum(1 for ac in planned if verdicts.get(ac) == "제외")
    out = "통과 %d/%d" % (passed, len(planned))
    return out + (", 제외 %d" % excluded if excluded else "")


def link(label, docs, folder):
    if folder not in docs:
        return None
    rel = docs[folder]["path"]
    target = rel[len("02_plan/"):] if folder == "02_plan" else "../" + rel
    return "[%s](%s)" % (label, target)


def render(tasks):
    nums = sorted(set(num for num, _ in tasks))
    nxt = "%02d" % (int(nums[-1]) + 1) if nums else "01"
    out = [
        "# 작업 목록",
        "",
        "> 이 파일은 `sdd/99_toolchain/tasks/build_index.py`가 만든다. 직접 고치지 않는다. 규칙은 `sdd/README.md` \"문서 체계\".",
        "",
        "- 다음 작업 번호: **%s**" % nxt,
        "- 번호는 섹션과 상관없는 sdd 전체 일련번호다. 섹션 폴더 안의 번호 공백은 다른 섹션이 쓴 번호다.",
        "- 작업 기록은 작업이 끝난 시점의 기록이다. \"이후 변경\"에 번호가 있으면 그 작업이 결과를 바꿨다. 지금 상태는 `01_planning`을 본다.",
        "- AC는 %d번부터의 수용조건 판정이다(R-059). `통과 n/m`은 04_verify \"AC 판정\" 기준, `m개`는 판정 전이다." % AC_FROM,
        "",
        "| 번호 | 섹션 | 작업 | 요구사항 | 상태 | AC | 이후 변경 | 기록 |",
        "|---|---|---|---|---|---|---|---|",
    ]
    for (num, name), docs in sorted(tasks.items()):
        main = docs.get("02_plan") or next(iter(docs.values()))
        h = main["header"]
        if is_living(docs):
            status = "기준 문서"
        else:
            status = status_word(h) or "—"
        reqs = ", ".join(REQ.findall(h.get("요구사항", ""))) or "—"
        later = ", ".join(later_refs(h.get("이후 변경"))) or "—"
        links = " · ".join(x for x in (link("계획", docs, "02_plan"), link("구현", docs, "03_build"), link("검증", docs, "04_verify")) if x)
        out.append("| %s | %s | %s | %s | %s | %s | %s | %s |" % (num, main["section"], main["title"].replace("|", "/"), reqs, status, ac_summary(num, docs), later, links))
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
