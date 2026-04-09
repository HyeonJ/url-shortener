# 오케스트레이션 프롬프트 모음

> Shortly 프로젝트에서 실제 사용한 프롬프트를 단계별로 정리.
> 다른 프로젝트에서도 프로젝트명/경로만 바꿔서 재사용 가능.

---

## 문서 작성 순서

```
PRD → (로드맵) → Tech Spec → Task Breakdown → Interface Contract → CLAUDE.md → 에이전트 작업 지시
```

---

## 1. PRD 작성

별도 프롬프트 없이 로컬 Claude에게 자유롭게 지시해도 됨. 단, 완성 후 아래 체크리스트로 검증:

### PRD 검증 체크리스트
- [ ] 성공 지표(KPI)가 있는가?
- [ ] 유저 플로우가 있는가?
- [ ] 엣지 케이스가 명시돼 있는가?
- [ ] Must-have / Nice-to-have 분리돼 있는가?
- [ ] Out of Scope이 명확한가?
- [ ] 비기능 요구사항에 수치가 있는가? (응답시간, 동시접속 등)

---

## 2. Tech Spec 작성 프롬프트

```
PRD(`docs/PRD.md`)를 읽고 기술 스펙을 `docs/tech-spec.md`에 작성해줘.

포함할 내용:
1. 핵심 알고리즘 설계 + 대안 비교표 (왜 이 방식을 선택했는지)
2. DB 스키마 (DDL + 인덱스 + 설계 결정 이유)
3. API 엔드포인트 설계 (Method, Path, 요청/응답 스펙)
4. 캐시 전략 (키 패턴, TTL, HIT/MISS 흐름도)
5. 프로젝트 구조 (패키지/디렉토리 트리)
6. 기술 결정 요약 테이블
```

### Tech Spec 검증 체크리스트
- [ ] 동시성 이슈가 고려돼 있는가? (DB 레벨 원자적 연산 등)
- [ ] 캐시와 실제 데이터 불일치 시나리오가 처리돼 있는가?
- [ ] 보안 체크 시점이 명시돼 있는가? (생성 시? 조회 시?)

---

## 3. Task Breakdown 작성 프롬프트

```
PRD(`docs/PRD.md`)와 기술 스펙(`docs/tech-spec.md`)을 읽고, 에이전트에게 넘길 수 있는 **태스크 분해서(Task Breakdown)**를 `docs/task-breakdown.md`에 작성해줘.

**규칙:**
1. 태스크는 **에이전트 1명이 독립적으로 완료할 수 있는 단위**로 쪼갤 것
2. 각 태스크에 포함할 내용:
   - 태스크 ID (T-001, T-002...)
   - 제목
   - 담당 영역 (backend / frontend / infra)
   - 선행 태스크 (의존성, 없으면 '없음')
   - 입력: 이 태스크를 시작하기 위해 필요한 것 (파일, 스펙, 인터페이스 등)
   - 산출물: 이 태스크가 완료되면 나오는 것 (파일 목록, API 등)
   - 완료 조건 (Done Criteria): 뭐가 되면 끝인지 구체적으로
   - 예상 난이도 (S/M/L)
3. **병렬 실행 가능한 태스크끼리 그룹(Phase)**으로 묶을 것
   - Phase 1: 동시에 시작 가능한 태스크들
   - Phase 2: Phase 1 완료 후 시작 가능한 태스크들
   - ...
4. frontend ↔ backend 간 **인터페이스 계약** (API 스펙)이 확정된 상태이므로, 양쪽을 병렬로 배치할 수 있는지 고려할 것
5. 테스트는 각 태스크의 완료 조건에 포함시킬 것 (별도 태스크로 분리 X)
```

> **참고:** "PRD, tech-spec 읽고 태스크 분해서 작성해줘" 같은 심플 프롬프트로도 결과가 나오지만, 위 상세 프롬프트 대비 병렬 배치/완료 조건/입출력 명시가 부족한 결과가 나옴.

---

## 4. Interface Contract 작성 프롬프트

```
기술 스펙(`docs/tech-spec.md`)의 API 엔드포인트 설계를 기반으로, frontend ↔ backend 간 **인터페이스 계약서(Interface Contract)**를 `docs/interface-contract.md`에 작성해줘.

**목적:** BE/FE 에이전트가 서로의 코드를 보지 않고도 병렬로 개발할 수 있도록, 양쪽이 합의하는 유일한 진실의 원천(Single Source of Truth)

**각 API 엔드포인트마다 포함할 내용:**
1. **Method + Path** (예: POST /api/v1/urls)
2. **Request** — Headers, Body (JSON 필드별 타입 + 필수 여부 + 제약조건 + 예시값)
3. **Response** — 상태코드별 Body (성공 + 각 에러 케이스 모두)
4. **에러 응답 코드표** — HTTP 상태 + errorCode + message 매핑
5. **요청/응답 예시** — curl 또는 httpie로 복붙 가능한 실제 예시

**추가 섹션:**
- **공통 응답 래퍼**: `ApiResponse<T>` 구조 확정 (success, data, message 필드 타입)
- **공통 에러 코드**: 전체 에러코드 enum 표 (코드 + HTTP 상태 + 설명)
- **페이징 규격**: page/size/sort 파라미터 규칙 + 응답 구조
- **날짜/시간 형식**: ISO 8601 등 포맷 확정
- **CORS 설정**: 허용 origin, methods
```

---

## 5. CLAUDE.md 작성

에이전트한테 시키지 말고 오케스트레이터가 직접 작성. 템플릿:

```markdown
# {프로젝트명}

## 프로젝트 개요
(한 줄 설명)

## 문서
- `docs/PRD.md` — 제품 요구사항
- `docs/tech-spec.md` — 기술 설계
- `docs/task-breakdown.md` — 태스크 분해서
- `docs/interface-contract.md` — BE↔FE 인터페이스 계약

## 기술 스택
(기술 스택 나열)

## 에이전트 규칙
- 작업 전 반드시 docs/ 문서를 읽을 것
- interface-contract.md가 BE↔FE 간 유일한 진실의 원천
- 태스크 완료 시 아래 체크리스트에 [x] 표시할 것
- 테스트 통과가 완료 조건에 포함됨

## 진행 상황
### Phase 1 — (Phase 이름)
- [ ] T-001: (태스크명)
- [ ] T-002: (태스크명)
...
```

---

## 6. 에이전트 작업 지시 프롬프트

### 첫 Phase (상세)

**BE 에이전트:**
```
너는 {프로젝트명}의 **BE 에이전트**야. 아래 문서를 먼저 읽어:
- docs/PRD.md, docs/tech-spec.md, docs/task-breakdown.md, docs/interface-contract.md

**Phase 1 태스크를 순서대로 진행해:**
1. **T-001**: (태스크 제목) — (핵심 요구사항). (완료 조건).
2. **T-003**: (태스크 제목) — (핵심 요구사항). (완료 조건).

완료한 태스크는 CLAUDE.md에 [x] 표시. 완료되면 "Phase 1 BE 완료" 알려줘.
```

**FE 에이전트:**
```
(동일 패턴, FE 태스크만 다름)
```

### 후속 Phase (간결)

문서가 잘 돼있으면 이 정도로 충분:
```
CLAUDE.md와 docs/ 읽고 T-008, T-009, T-010 순서대로 진행해.
완료하면 CLAUDE.md에 [x] 표시.
```

### 오케스트레이터 운용 규칙
- 두 세션 동시에 프롬프트 넣고 실행
- 한쪽이 먼저 끝나면 **기다리지 말고** 선행 조건 만족된 다음 태스크 바로 투입
- 둘 다 완료 보고하면 → 다음 Phase 프롬프트 전달
- 에러 발생 시 멘토 세션에 문의

---

## 7. 멘토 세션 프롬프트

오케스트레이터가 문서를 다 외울 수 없을 때, 별도 Claude 세션을 열어서 조언 받기:

```
너는 바이브 코딩 오케스트레이터의 멘토야.
나는 오케스트레이터이고, BE/FE 에이전트(각각 별도 Claude 세션)에게 작업을 지시하고 있어.
docs/ 폴더의 문서들을 참고해서 나를 도와줘:
- 다음 Phase 프롬프트 작성
- 에이전트 결과물 검증/피드백
- 에이전트 에러 해결
- 병렬 작업 조율 조언
```

---

## 8. 자동화 오케스트레이터 (향후)

쉘 스크립트 + `claude -p`로 수동 개입 없이 Phase 자동 진행:

```bash
#!/bin/bash
# 예시: Phase 3 BE 자동 실행
claude -p "CLAUDE.md와 docs/ 읽고 T-008, T-009, T-010 순서대로 진행해. 완료하면 CLAUDE.md에 [x] 표시." \
  --dangerously-skip-permissions

# 멘토가 다음 태스크 판단
NEXT=$(claude -p "CLAUDE.md 보고 다음으로 진행할 BE 태스크 번호만 알려줘" --dangerously-skip-permissions)
echo "다음 태스크: $NEXT"
```

다른 옵션:
- **Claude Code Subagent** — Agent 도구로 BE/FE 서브에이전트 병렬 실행
- **Claude Agent SDK** — Python/TS로 오케스트레이터 로직 구현
