---
name: sdd
description: "Use for any software development request in a repository that treats `sdd/` as the canonical delivery system. Trigger on requests like develop, implement, build, code, work on, modify, fix, patch, refactor, test, verify, deploy, monitor, or screen/UI-driven prompts such as 화면명세서, 화면설계서, 화면 설계, 화면, 화면 스펙, UI, 디자인, 디자인 가이드, screen spec, screen design, or design guide. The workflow is always SDD-first: inspect and update `sdd/01_planning`, create or update the task plan under `sdd/02_plan`, implement the change, record execution in `sdd/03_build`, capture validation in `sdd/04_verify`, and record deployment or monitoring in `sdd/05_operate` when rollout happens."
---

# SDD Development

## Overview

Use this skill for implementation work in repositories that treat `sdd/` as the canonical delivery record.

This skill enforces one workflow:
1. inspect and fix relevant `sdd/01_planning` artifacts first,
2. create or update the task plan under `sdd/02_plan/<section>/`,
3. perform the code work,
4. record the current implementation summary in `sdd/03_build`,
5. record the current retained verification summary in `sdd/04_verify`,
6. record deployment and monitoring outcomes in `sdd/05_operate` when rollout happens.

When rollout is explicitly in scope, and the repository has separate DEV and PROD environments, this skill enforces a staged release rule: deploy to DEV first, complete the retained full-layer validation surface there, promote to PROD only after DEV passes, then rerun the same retained validation surface in PROD. If PROD validation fails, rollback is required unless the user explicitly redirects and that risk is recorded.
For persistence-affecting work, this skill also enforces schema-parity verification. Always compare migration or model intent against the real DEV and PROD schema state for the affected database objects instead of assuming deployed reality matches the code.
Unless the user explicitly forbids it, durable work is not complete at code-edit state. Finish with a coherent git commit, push the retained result to the configured remote, and if the repository ships an installable package or CLI, publish the new version and verify the registry reflects it.

Read [references/section-map.md](references/section-map.md) when you need the exact destination inside `sdd/`.
For screen-spec-driven UI work, reusable static assets from the spec must be extracted through the repo's canonical asset builder before being used in code.
For screen-spec-driven layout work, inspect the repo's canonical design guide builder first when one exists.
For local screen exactness, treat the repo's Playwright exactness runner and suite registry as the canonical automation gate when they exist.
For verification work, treat regression scope selection as a required retained artifact and carry it through `sdd/02_plan`, `sdd/03_build`, and `sdd/04_verify`.
Do not infer rollout scope from the existence of `sdd/05_operate` alone; require rollout only when the user asks for deployment or the repo's current policy/plan makes rollout part of completion.
When a repo or team treats DEV deployment from `main` as the completion bar, temporary branches or worktrees are only working space. Before calling the task deployed, land the final retained change on `main` and push `origin/main`.

## When To Use

Use this skill when:
- the repository has `sdd/01_planning`, `02_plan`, `03_build`, `04_verify`, `05_operate`,
- the user gives a development instruction such as `개발해`, `작업해`, `구현해`, `수정해`, `고쳐`, `리팩토링해`, `테스트해`, `배포해`,
- the user asks for screen/UI work with prompts such as `화면명세서`, `화면설계서`, `화면 설계`, `화면`, `화면 스펙`, `UI`, `디자인`, `디자인 가이드`, `screen spec`, `screen design`, or `design guide`,
- the user wants work to be traceable through those folders,
- the task includes both implementation and documentation/verification updates,
- the task may end in deployment or operational follow-up.

Do not use this skill for:
- casual questions with no repo changes,
- one-off local debugging where no durable SDD record is needed,
- repositories that do not use `sdd/` as their primary document system.

## Workflow

### 1. Inspect Planning First

- Identify the impacted planning area before editing code.
- In this repo (R-060), the context pack `sdd/01_planning/00_context/` holds the cross-cutting rules with IDs (C2 code, C3 common modules, C4 response/errors, C5 data, C6 security, C8 actors/boundary). C2–C6 and C8 are auto-loaded through `@` lines in `CLAUDE.md`; read C7 (reference implementation) before building a new screen or API, and reuse C3 modules instead of writing new ones. Refer to rules by ID in plans, reviews, and verify notes. A rule change is a requirement of its own: edit the context file and its README change log, never paste rule text back into `CLAUDE.md`.
- Open only the relevant artifacts in `sdd/01_planning`:
  - feature
  - screen
  - architecture
  - data
  - api
  - iac
  - integration
  - nonfunctional
  - security
  - test
- If the implementation has already drifted from planning, update the planning artifact first or at least record the drift before coding.

### 2. Create Or Update The Plan

- Create or reuse a durable plan file under `sdd/02_plan/<section>/`.
  - In this repo, follow `sdd/README.md` "문서 체계": the file name is `NN-<topic>.md` where `NN` is the next number across all of `sdd` (top of `sdd/02_plan/README.md`), the section is the one the task mainly changes, and the header table has `요구사항` and `상태` rows.
  - Find earlier tasks on the same area (task index, ledger). If this task changes their result, plan to add `| 이후 변경 | ... |` to their 02_plan and 03_build headers when this task finishes.
- Prefer the repo's planning scaffold if available.
- The plan must include:
  - scope
  - assumptions
  - acceptance criteria
    - In this repo (task 61 onward, R-059): a table `| AC | 수용조건 | 확인 방법 |` as the first table under `## 완료 기준`, one row per criterion with ID `R-NNN-ACn` (numbered within the requirement, never reused; a later task on the same requirement continues the numbering). Write each AC so it can be judged (input/action → expected result; normal, boundary, and failure cases as separate rows) and name a re-runnable check (regression ID, unit test, `99_toolchain` script). Rules: `sdd/README.md` "수용조건(AC) ID".
  - execution checklist
  - current notes
  - validation
- For any task that may end in deployment, acceptance criteria must explicitly include the DEV gate, the matching PROD gate, the retained full-layer test surface, and the rollback trigger/path.
- For any task that touches persistence, models, repositories, migrations, SQL, ORM mappings, or runtime failures that may involve schema drift, acceptance criteria must explicitly include DEV/PROD schema verification.
- Keep exactly one checklist item in progress.

### 3. Implement Against The Plan

- Make code changes only after the impacted planning artifact and plan are aligned enough to proceed.
- Update the plan current notes after meaningful edits or decisions.
- When document generators or capture pipelines are involved, keep those tools under `sdd/99_toolchain`.
- For local screen exactness, treat Playwright as the canonical automation gate unless the repo documents a stronger exact gate for that surface.
  - In repos created from this template, prefer `python3 sdd/99_toolchain/01_automation/run_playwright_exactness.py --suite <suite-id>` over ad-hoc `npx playwright test ...`.
  - Keep the suite registry in `sdd/99_toolchain/01_automation/playwright_exactness_manifest.py`.
  - Browser Use, manual screenshots, or semantic extraction can supplement diagnosis, but they do not replace the retained Playwright exactness gate when a suite exists.
  - If the needed suite does not exist yet, add or extend it in the same task and register it before calling the work complete.
- When the task depends on icons, logos, illustrations, or other static assets visible in a screen spec, use the repo's canonical Asset Spec Builder first.
  - In repos created from this template, this is typically `sdd/99_toolchain/01_automation/spec_asset_builder.py` or a wrapper/manifest around it.
  - Reusable asset planning records belong under `sdd/01_planning/02_screen/assets/`.
  - Build the runtime asset from the approved PDF/image source instead of hand-tracing or screenshot-cropping it.
  - Use exact verification such as `--verify-exact` when the asset is expected to match the source crop exactly.
  - Record the source, manifest, generated asset path, and any exception in `sdd/03_build` and `sdd/04_verify`.
  - Only fall back to manual recreation when the builder cannot express the asset, and explicitly document that exception in the plan/build/verify trail.
- When the task depends on spacing, layout density, typography, color rhythm, or component hierarchy derived from a screen spec, inspect the repo's canonical design guide builder first.
  - In repos created from this template, inspect `sdd/99_toolchain/01_automation/README.md` and use the actual builder, wrapper, or manifest that exists in the repo.
  - Use the generated guide as the working baseline before manual spacing or palette tweaks.
  - If the repo does not provide a design guide builder yet, document the manual interpretation source in plan/build/verify.
- Define the regression surface before calling implementation complete.
  - Start from `sdd/02_plan/10_test/regression_verification.md`.
  - Identify the direct target plus any upstream, downstream, and shared surfaces affected by the change.
  - If the change touches shared routing, shell/auth, shared state, common components, contracts, generated assets, or builder output, widen the regression scope instead of validating only the edited module.
  - Record the selected regression scope and any justified exclusions in plan/build/verify.
- When rollout is in scope, define one retained full-layer validation surface and reuse it in DEV and PROD.
  - Include the relevant app/runtime entrypoints, API/contracts, persistence/schema, jobs or workflow side effects, shared integrations, and health/monitoring checks affected by the change.
  - Do not promote to PROD with a narrower verification surface than the DEV gate unless the user explicitly approves that exception and it is recorded.

### 4. Record Build Summary

- Record what you implemented in `sdd/03_build`.
- Use:
  - `03_build/01_feature` for feature implementation summaries
  - `03_build/02_screen` for screen implementation summaries
  - `03_build/03_architecture`, `06_iac`, `10_test` for current-state cross-cutting summaries
- Keep entries factual: implemented scope, modules, assets, contracts, and user-visible behavior as of this task's completion.
- In this repo, task records (`NN-<topic>.md`) are snapshots and are not rewritten after the task ends. Current state belongs in `sdd/01_planning` (update it when the architecture or behavior changes). When this task changes an earlier task's result, add the `이후 변경` row to that earlier task's 02_plan and 03_build headers.

### 5. Record Verification

- Record retained verification status in `sdd/04_verify`.
- Use:
  - `04_verify/01_feature` for feature verification summaries
  - `04_verify/02_screen` for screen verification summaries
  - `04_verify/03_architecture`, `06_iac`, `10_test` for current retained checks and residual risk
- Never claim completion without command-level validation evidence.
- In this repo (task 61 onward, R-059): add `## AC 판정` with a table `| AC | 판정 | 증거 |` covering every AC of the 02_plan exactly once. Verdict is one of `통과`·`실패`·`미구현`·`제외`; evidence is a verbatim verdict line or a result-table ID in the same doc; `제외` needs the reason and who decided. A task whose status is 완료 must have no `실패`/`미구현`. `build_index.py --check` enforces this.
- For staged DEV -> PROD rollout, verification must use the same retained full-layer validation surface in both environments.
  - Run the full-layer validation in DEV after deployment and treat it as a hard gate before PROD promotion.
  - After PROD deployment, rerun the same retained validation surface in PROD.
  - If PROD validation fails, execute rollback or the approved recovery procedure immediately and record the failure and recovery outcome.
- For persistence-affecting work, verification must include real schema evidence from both DEV and PROD when those environments exist.
  - Check migration state and actual runtime schema separately.
  - Validate the tables, columns, indexes, constraints, triggers, defaults, and any legacy compatibility objects touched by the change.
  - Record the commands or queries used, the environments checked, and the drift or parity result.
- Regression verification is mandatory.
  - Verification must cover the direct surface and the retained upstream/downstream/shared surfaces selected from the regression baseline.
  - If no automation exists for a needed regression slice yet, run the best available manual or command checks and record that gap as current residual risk.
  - When a Playwright suite exists for the surface, record the canonical runner command, suite id, screenshot/json artifact paths, and any live-vs-local split explicitly.

### 6. Record Operate Outcomes

- If deployment or runtime follow-up happens, update `sdd/05_operate`.
- Use:
  - `05_operate/01_runbooks` for durable operating procedure changes
  - `05_operate/02_delivery_status` for the current live state and monitoring baseline
- Record:
  - what was deployed
  - which live baseline is current
  - how it is monitored
  - any current residual risk
- For staged DEV -> PROD rollout, record the DEV gate, PROD gate, and any rollback outcome explicitly.
- When the DEV deployment baseline is tied to `main`, do not treat a side-branch push as sufficient. Merge, cherry-pick, or otherwise replay the final change onto `main`, push `origin/main`, then record the deployment evidence against that `main` baseline.

### Delegation Points (this repo, R-046)

This repo defines three read/report-only subagents in `.claude/agents/`. They report; the main session decides, edits code, writes `sdd/` records, and commits.

| Step | Who | When |
|---|---|---|
| Planning review, open decisions (roadmap ch.7), R-NNN registration | main | always (needs the user) |
| Impact survey: references in `src/main` + `src/test`, call paths, regression ID candidates, earlier tasks and whether this task changes their result (`이후 변경`) | `sdd-researcher` | before writing the 02_plan, when the change deletes/renames/changes behavior across files |
| 02_plan, implementation | main | always |
| Rule review of the diff against `CLAUDE.md` "꼭 지킬 것" and `sdd/README.md` "문서 체계" (incl. `build_index.py --check`) | `sdd-reviewer` | after implementation, before verification. Fix violations in main, then re-run if the fix was not trivial |
| Verification run (B1, B4, B2, B3, F scenarios, `99_toolchain`) | `sdd-verifier` | after review. **One at a time**: there is a single dev DB and port, and some tools mutate the DB |
| 03_build, 04_verify, ledger, task index, commit, push | main | always |

- Subagents start cold. Always pass: R-NNN, the task doc path, the target symbols or diff range, and (for the verifier) the regression IDs, baseline numbers, and the AC list with each AC's check method (task 61 onward).
- Use as evidence in `04_verify` only the verbatim verdict lines a subagent reports (e.g. `Tests run: 33, Failures: 0, ...`). A report that says "passed" without them is not evidence; re-run in main.
- Do not delegate tiny tasks (a one-line doc fix, a ledger update). The researcher and reviewer pay off on multi-file code changes; the verifier pays off whenever the run produces long logs.
- Do not run implementation in parallel subagents: one working tree, one dev environment, and the 02/03/04 records must stay consistent.

## Guardrails

- Do not create or repopulate a parallel `docs/` tree when `sdd/` exists.
- Do not skip planning review just because the code change looks small.
- Do not leave build, verify, or operate evidence only in chat text when it should live in `sdd/`.
- Do not stop after local edits when durable changes remain; commit and push are the default completion bar unless the user explicitly forbids them.
- Do not leave a publishable package or CLI unpublished after changing shipped behavior or instructions unless the user explicitly forbids publish.
- When PROD rollout is in scope, do not promote to PROD before the retained full-layer DEV validation surface has passed.
- When PROD rollout is in scope, do not use a weaker PROD validation surface than the one that gated DEV unless the user explicitly approves and that risk is recorded.
- When PROD rollout is in scope, do not stop at "PROD deployment succeeded"; post-deploy PROD validation is mandatory.
- When PROD rollout is in scope, do not leave a failed PROD deployment unreconciled; rollback or the approved recovery procedure must be executed and recorded.
- Do not assume local tests, migration heads, or current model code prove deployed schema parity.
- Do not skip DEV/PROD schema inspection for persistence-affecting work when schema drift could influence behavior.
- Do not manually redraw screen-spec static assets when a canonical Asset Spec Builder exists for the repo; extract them first and use the generated asset.
- Do not skip a relevant screen automation builder just because the requested UI change looks like a small manual tweak.
- Do not stop verification at the edited file, route, or screen when the change can affect shared or adjacent behavior.
- Do not omit regression scope selection from the retained SDD trail.
- Do not update `05_operate` for tasks that never reached deployment; explicitly note that rollout did not happen instead.
- Do not call a DEV rollout complete from a temporary branch when the repo or team baseline expects the deployed change to be on `origin/main`.

## Output Standard

By the end of an implementation task, the expected trail is:
- planning artifact reviewed or corrected,
- plan file updated,
- build summary written,
- verification summary written, including selected regression scope and residual risk,
- in this repo (task 61 onward), every AC `R-NNN-ACn` in the plan judged in 04_verify `## AC 판정`, none left `실패`/`미구현` when the task is 완료,
- operate status updated if rollout occurred,
- in this repo, task index regenerated and `sdd/99_toolchain/tasks/build_index.py --check` passing,
- coherent git commit created and pushed,
- publishable package/CLI인 경우 registry publish and latest verification completed unless the user explicitly forbade it.

When PROD rollout is in scope, the retained completion state also requires:
- DEV deployment happened first and the retained full-layer DEV validation surface passed,
- the same retained full-layer validation surface was executed again in PROD,
- DEV/PROD schema state was checked and recorded when schema could influence behavior,
- any PROD validation failure produced rollback or recovery evidence in verify/operate.
