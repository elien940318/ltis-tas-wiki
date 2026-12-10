<!--
title: [개선 보고서] R-046 서브에이전트 도입(조사·리뷰·검증)
tags: 개선보고서, R-046, 작업체계, 서브에이전트
by: admin
stage: s01
req: R-046
summary: 영향 범위 조사·규칙 리뷰·검증 실행을 보고만 하는 서브에이전트 3개에 맡기고, 판정 줄 원문만 증거로 씀
-->
# [개선 보고서] R-046 서브에이전트 도입(조사·리뷰·검증)

| 항목 | 내용 |
|---|---|
| 요구사항 | R-046 (2026-11-24) |
| 단계 | 작업 체계 |
| 커밋 | `24975b3` |
| 작업 기록 | `sdd/*/06_iac/25-subagents.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
작업이 커지면서 참조 검색·규칙 대조·긴 검증 로그가 대화 문맥을 채웠다.
### 원인
결과만 필요한 일(조사·리뷰·검증)과 판단이 필요한 일(계획·구현·기록)이 한 세션에 섞여 있었다.

## 2. 사용자 스토리 및 상세 요구사항
- 개발자로서, 구현 전에 영향 범위를, 구현 뒤에 규칙 위반을, 마지막에 검증 결과를 따로 받아 보고 싶다.
- 서브에이전트는 보고만 한다. 코드·기록·커밋은 메인 세션이 한다.

```mermaid
sequenceDiagram
  participant M as 메인 세션
  participant R as sdd-researcher
  participant V as sdd-reviewer
  participant T as sdd-verifier
  M->>R: R-NNN, 바꿀 심볼
  R-->>M: 참조(src/main+src/test), 회귀 후보
  M->>M: 계획·구현
  M->>V: diff 범위
  V-->>M: 규칙별 통과·위반
  M->>T: 회귀 ID, 기준선
  T-->>M: 판정 줄 원문
```

## 3. 수용 기준
- `.claude/agents/`에 세 정의가 있고, 위임 지점이 SKILL.md에 있다.
- 검증은 개발 DB가 하나라 한 번에 하나, 04_verify에는 판정 줄 원문만 쓴다.

## 4. 검증 시나리오
1. 다음 작업에서 조사 → 리뷰 → 검증을 차례로 맡긴다 → 각 보고가 정해진 형식으로 온다.

## 5. 기능 명세 및 설계
**개선 후** (`.claude/agents/sdd-reviewer.md` 머리)
```yaml
name: sdd-reviewer
tools: Read, Grep, Glob, Bash
model: sonnet
```
- 규칙 원문은 정의에 복사하지 않고 실행할 때 `CLAUDE.md`·`sdd/README.md`를 읽게 했다(규칙이 바뀌어도 정의를 고치지 않음).

## 6. 성능 목표 및 성공 지표
- 해당 없음(작업 방식). 지표: 메인 세션 문맥에 긴 로그 대신 판정 줄만 남는다.

## 7. 관련 산출물
- `.claude/agents/*.md`, SKILL.md "Delegation Points", `CLAUDE.md` 작업 방식
