<!--
title: [개선 보고서] R-073 운영·유지보수 문서 8개
tags: 개선보고서, R-073, 문서, 운영, 유지보수
by: admin
stage: s14
req: R-073
summary: 권한 표, 데이터 사전, 용어집, 운영 절차서(안), 설정·환경 변수, 의존성·업그레이드 정책, 알려진 제약, 관리자 업무 안내
-->
# [개선 보고서] R-073 운영·유지보수 문서 8개

| 항목 | 내용 |
|---|---|
| 요구사항 | R-073 (2026-12-09) |
| 단계 | (로드맵 밖) 유지보수 |
| 커밋 | `679f965` |
| 작업 기록 | `sdd/*/03_architecture/72-maintenance-docs.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
운영·권한 규칙이 70여 개 작업 기록의 "남은 위험"과 본문에 흩어져 있었다.
### 원인
- 작업 기록은 끝난 시점의 기록이라 고치지 않는다. "지금 상태"를 모은 문서가 따로 필요했다.

## 2. 사용자 스토리 및 상세 요구사항
- 운영자로서, 백업·복원·업그레이드·장애 대응을 한 문서에서 보고 싶다.
- 관리자로서, 가입 승인·등급·그룹·공간 권한을 버튼 이름 그대로 안내받고 싶다.

```mermaid
flowchart TB
  S["작업 기록 40~71의 남은 위험·결정"] --> K["known-issues.md"]
  D[("information_schema: 테이블 31개 주석")] --> DD["data-dictionary.md"]
  C["보안 XML·SpacePermissionService"] --> PM["permission-matrix.md"]
  Y["application.yml·환경 변수"] --> CF["configuration.md"]
  O["operations.md · dependencies.md · glossary.md · admin-guide.md"]
```

## 3. 수용 기준
- 문서 8개가 `01_planning`에 있고 `runtime-architecture.md` 머리에서 찾을 수 있다.
- 화면 문구·버튼 이름은 화면 파일에서 뽑아 맞춘다.

## 4. 검증 시나리오
1. 데이터 사전의 컬럼과 개발 DB의 `information_schema` 대조.
2. 권한 표의 경로와 기능 지도(R-072) 대조.

## 5. 기능 명세 및 설계
| 문서 | 내용 |
|---|---|
| `09_security/permission-matrix.md` | 회원 등급(1·3·8·9), 공간 권한(관리·수정·조회), 기능별 필요한 권한 |
| `04_data/data-dictionary.md` | 테이블별 뜻·주의점, 사용 안 함 표시로 지우기 등 공통 규칙 |
| `03_architecture/glossary.md` | 서비스 용어·개발 용어 |
| `06_iac/operations.md` | 백업(DB `mysqldump` + 데이터 볼륨 `tar`, 같은 시점)·복원·업그레이드·장애 대응 9가지 |
| `06_iac/configuration.md` | 환경 변수 표(prod 필수 여부) |
| `06_iac/dependencies.md` | 버전 고정·2주 규칙, 고정 이유, 보류된 큰 전환 |
| `08_nonfunctional/known-issues.md` | 기능 제약 11, 운영·데이터 14, 코드 정리 6, 덜 검증된 부분 4 |
| `02_screen/admin-guide.md` | 관리자 업무 안내 |

## 6. 성능 목표 및 성공 지표
- 해당 없음(문서).

## 7. 관련 산출물
- 위 8개, CLAUDE.md "프로젝트"의 먼저 읽을 문서
