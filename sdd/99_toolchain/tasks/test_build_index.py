"""build_index.py의 단위 테스트 (R-059). 표준 라이브러리 unittest, 임시 sdd 트리를 만들어 검사한다.

실행 (저장소 루트, Git Bash는 MSYS_NO_PATHCONV=1):
  docker run --rm -v "$(pwd -W 2>/dev/null || pwd)":/repo -w /repo python:3-alpine \
    python sdd/99_toolchain/tasks/test_build_index.py -v

테스트 이름 앞의 R-059-ACn은 그 테스트가 확인하는 수용조건이다(sdd/README.md "수용조건(AC) ID").
"""
import os
import shutil
import sys
import tempfile
import unittest

sys.dont_write_bytecode = True  # 저장소에 __pycache__를 남기지 않는다
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_index as bi  # noqa: E402

PLAN_AC = """
## 완료 기준
| AC | 수용조건 | 확인 방법 |
|---|---|---|
{rows}

## 회귀 범위
- 없음
"""

VERIFY_AC = """
## AC 판정
| AC | 판정 | 증거 |
|---|---|---|
{rows}
"""


def plan_doc(num, name, req="R-100", status="진행", ac_rows=None, extra=""):
    text = "# %s. %s — 실행 계획\n\n| 항목 | 내용 |\n|---|---|\n| 요구사항 | %s |\n| 상태 | %s |\n%s\n## 범위\n- 시험\n" % (num, name, req, status, extra)
    if ac_rows is not None:
        text += PLAN_AC.format(rows="\n".join(ac_rows))
    return text


def other_doc(num, name, kind, req="R-100", ac_rows=None):
    text = "# %s. %s — %s\n\n| 항목 | 내용 |\n|---|---|\n| 요구사항 | %s |\n\n## 결과\n- 시험\n" % (num, name, kind, req)
    if ac_rows is not None:
        text += VERIFY_AC.format(rows="\n".join(ac_rows))
    return text


class SddTree:
    def __init__(self):
        self.root = tempfile.mkdtemp()

    def add(self, folder, base, text, section="03_architecture"):
        d = os.path.join(self.root, folder, section)
        os.makedirs(d, exist_ok=True)
        with open(os.path.join(d, base + ".md"), "w", encoding="utf-8") as f:
            f.write(text)

    def task(self, num, topic="x", req="R-100", status="진행", plan_ac=None, verify_ac=None, build=False):
        base = "%s-%s" % (num, topic)
        self.add("02_plan", base, plan_doc(num, topic, req, status, plan_ac))
        if build:
            self.add("03_build", base, other_doc(num, topic, "구현 기록", req))
        if verify_ac is not None:
            self.add("04_verify", base, other_doc(num, topic, "검증 기록", req, verify_ac))
        return base

    def errors(self):
        return bi.check(bi.collect(self.root))

    def render(self):
        return bi.render(bi.collect(self.root))

    def close(self):
        shutil.rmtree(self.root)


class AcTest(unittest.TestCase):
    def setUp(self):
        self.t = SddTree()

    def tearDown(self):
        self.t.close()

    def assertViolation(self, fragment):
        errors = self.t.errors()
        self.assertTrue(any(fragment in e for e in errors), "'%s' 위반이 없음: %s" % (fragment, errors))

    def assertClean(self):
        self.assertEqual(self.t.errors(), [])

    # R-059-AC1
    def test_ac1_plan_without_ac_from_61(self):
        self.t.task("61")
        self.assertViolation("AC 표가 없음")

    def test_ac1_empty_ac_table(self):
        self.t.task("61", plan_ac=[])
        self.assertViolation("AC 표가 없음")

    def test_ac1_before_61_not_checked(self):
        self.t.task("60", status="완료", build=True, verify_ac=None)
        self.t.add("04_verify", "60-x", other_doc("60", "x", "검증 기록"))
        self.assertClean()

    def test_ac1_valid_plan(self):
        self.t.task("61", plan_ac=["| R-100-AC1 | 조건 | 테스트 |", "| R-100-AC2 | 조건 | 테스트 |"])
        self.assertClean()

    # R-059-AC2
    def test_ac2_bad_format(self):
        for bad in ("AC1", "R-100-AC0", "R-100-ac1", "R-10-AC1"):
            with self.subTest(bad=bad):
                t = SddTree()
                try:
                    t.task("61", plan_ac=["| %s | 조건 | 테스트 |" % bad])
                    self.assertTrue(any("형식이 틀림" in e for e in t.errors()), bad)
                finally:
                    t.close()

    def test_ac2_requirement_not_in_header(self):
        self.t.task("61", plan_ac=["| R-200-AC1 | 조건 | 테스트 |"])
        self.assertViolation("헤더 요구사항에 없음")

    def test_ac2_requirement_range_in_header(self):
        self.t.task("61", req="R-010~R-035", plan_ac=["| R-020-AC1 | 조건 | 테스트 |"])
        self.assertClean()

    def test_ac2_duplicate_in_task(self):
        self.t.task("61", plan_ac=["| R-100-AC1 | 조건 | 테스트 |", "| R-100-AC1 | 조건2 | 테스트 |"])
        self.assertViolation("두 번 정의함")

    def test_ac2_duplicate_across_tasks(self):
        self.t.task("61", "a", plan_ac=["| R-100-AC1 | 조건 | 테스트 |"])
        self.t.task("62", "b", plan_ac=["| R-100-AC1 | 조건 | 테스트 |"])
        self.assertViolation("61-a에서 이미 정의함")

    def test_ac2_empty_criterion(self):
        self.t.task("61", plan_ac=["| R-100-AC1 |  | 테스트 |"])
        self.assertViolation("수용조건이 비어 있음")

    # R-059-AC3
    def test_ac3_verify_without_table(self):
        self.t.task("61", plan_ac=["| R-100-AC1 | 조건 | 테스트 |"])
        self.t.add("04_verify", "61-x", other_doc("61", "x", "검증 기록"))
        self.assertViolation("'## AC 판정' 표가 없음")

    def test_ac3_missing_and_extra(self):
        self.t.task("61", plan_ac=["| R-100-AC1 | 조건 | 테스트 |", "| R-100-AC2 | 조건 | 테스트 |"],
                    verify_ac=["| R-100-AC1 | 통과 | `OK` |", "| R-100-AC3 | 통과 | `OK` |"])
        self.assertViolation("R-100-AC2의 판정이 없음")
        self.assertViolation("R-100-AC3는 02_plan에 없는 AC")

    def test_ac3_bad_verdict_and_empty_evidence(self):
        self.t.task("61", plan_ac=["| R-100-AC1 | 조건 | 테스트 |", "| R-100-AC2 | 조건 | 테스트 |"],
                    verify_ac=["| R-100-AC1 | 됨 | `OK` |", "| R-100-AC2 | 통과 | — |"])
        self.assertViolation("판정 '됨'")
        self.assertViolation("R-100-AC2의 증거가 비어 있음")

    def test_ac3_escaped_pipe_in_evidence(self):
        self.t.task("61", plan_ac=["| R-100-AC1 | 조건 | 테스트 |"],
                    verify_ac=["| R-100-AC1 | 통과 | `a \\| b` |"])
        self.assertClean()

    # R-059-AC4
    def test_ac4_done_with_open_verdict(self):
        for verdict in ("실패", "미구현"):
            with self.subTest(verdict=verdict):
                t = SddTree()
                try:
                    t.task("61", status="완료 (2026-12-01)", build=True,
                           plan_ac=["| R-100-AC1 | 조건 | 테스트 |"],
                           verify_ac=["| R-100-AC1 | %s | 사유 |" % verdict])
                    self.assertTrue(any("완료인데 R-100-AC1가 %s" % verdict in e for e in t.errors()))
                finally:
                    t.close()

    def test_ac4_in_progress_with_open_verdict(self):
        self.t.task("61", plan_ac=["| R-100-AC1 | 조건 | 테스트 |"], verify_ac=["| R-100-AC1 | 실패 | 로그 |"])
        self.assertClean()

    def test_ac4_done_all_pass_or_excluded(self):
        self.t.task("61", status="완료", build=True,
                    plan_ac=["| R-100-AC1 | 조건 | 테스트 |", "| R-100-AC2 | 조건 | 테스트 |"],
                    verify_ac=["| R-100-AC1 | 통과 | `OK` |", "| R-100-AC2 | 제외 | 사용자 결정 2026-12-01 |"])
        self.assertClean()

    # R-059-AC5
    def test_ac5_index_column(self):
        self.t.task("60", "old")
        self.t.task("61", "judged", status="완료", build=True,
                    plan_ac=["| R-100-AC1 | 조건 | 테스트 |", "| R-100-AC2 | 조건 | 테스트 |", "| R-100-AC3 | 조건 | 테스트 |"],
                    verify_ac=["| R-100-AC1 | 통과 | `OK` |", "| R-100-AC2 | 통과 | `OK` |", "| R-100-AC3 | 제외 | 사유 |"])
        self.t.task("62", "planned", plan_ac=["| R-100-AC4 | 조건 | 테스트 |", "| R-100-AC5 | 조건 | 테스트 |"])
        out = self.t.render()
        self.assertIn("| 번호 | 섹션 | 작업 | 요구사항 | 상태 | AC | 이후 변경 | 기록 |", out)
        rows = {line.split("|")[1].strip(): line for line in out.split("\n") if line.startswith("| 6")}
        self.assertEqual(rows["60"].split("|")[6].strip(), "—")
        self.assertEqual(rows["61"].split("|")[6].strip(), "통과 2/3, 제외 1")
        self.assertEqual(rows["62"].split("|")[6].strip(), "2개")


if __name__ == "__main__":
    unittest.main()
