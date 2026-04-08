# Shortly — URL 단축 서비스

## 프로젝트 개요
Bitly 클론 URL 단축 서비스. 오케스트레이션 연습 프로젝트.

## 문서
- `docs/PRD.md` — 제품 요구사항
- `docs/tech-spec.md` — 기술 설계
- `docs/task-breakdown.md` — 태스크 분해서 (에이전트용)
- `docs/interface-contract.md` — BE↔FE 인터페이스 계약

## 기술 스택
- Backend: Java 21, Spring Boot 3.x, MyBatis, PostgreSQL, Redis, Flyway
- Frontend: React, Vite, TypeScript
- Infra: Docker Compose

## 에이전트 규칙
- 작업 전 반드시 docs/ 문서를 읽을 것
- interface-contract.md가 BE↔FE 간 유일한 진실의 원천
- 태스크 완료 시 아래 체크리스트에 [x] 표시할 것
- 테스트 통과가 완료 조건에 포함됨

## 진행 상황

### Phase 1 — 프로젝트 스캐폴딩
- [x] T-001: 백엔드 프로젝트 초기화
- [x] T-002: 프론트엔드 프로젝트 초기화
- [x] T-003: 로컬 인프라 (Docker Compose)

### Phase 2 — 기반 레이어
- [x] T-004: DB 마이그레이션 (Flyway)
- [x] T-005: 공통 응답 래퍼 + 예외 처리
- [x] T-006: Short Code 생성기
- [x] T-007: 프론트엔드 타입 + API 클라이언트

### Phase 3 — 핵심 기능 구현 (BE/FE 병렬)
- [x] T-008: URL 엔티티 + MyBatis Mapper
- [x] T-009: URL 서비스
- [x] T-010: URL 컨트롤러
- [x] T-011: 공통 UI (레이아웃 + 에러 처리)
- [x] T-012: 클릭 로그 엔티티 + Mapper
- [x] T-013: 메인 페이지 (URL 단축 UI)

### Phase 4 — 리다이렉트 + 통계 + 대시보드 (BE/FE 병렬)
- [x] T-014: 클릭 로그 서비스 + 비동기 처리
- [x] T-015: 리다이렉트 컨트롤러
- [x] T-016: 클릭 통계 API
- [x] T-017: 대시보드 페이지 (목록 + 통계 UI)

### Phase 5 — 캐시 + Rate Limiting
- [x] T-018: Redis 캐시 서비스
- [x] T-019: 리다이렉트에 캐시 적용
- [x] T-020: Rate Limiting

### Phase 6 — 통합 검증
- [x] T-021: E2E 통합 테스트
- [x] T-022: 빌드 검증 + 정리