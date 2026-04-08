# Shortly v1 — 태스크 분해서 (에이전트용)

> PRD와 기술 스펙 기반. 각 태스크는 에이전트 1명이 독립적으로 완료 가능한 단위다.
> frontend ↔ backend 간 API 스펙이 확정되어 있으므로 병렬 배치를 적극 활용한다.

---

## Phase 1 — 프로젝트 스캐폴딩 (동시 시작 가능)

### T-001: 백엔드 프로젝트 초기화

| 항목 | 내용 |
|------|------|
| **담당** | infra |
| **선행** | 없음 |
| **입력** | tech-spec.md § 기술 스택, § 프로젝트 구조 (백엔드) |
| **산출물** | `backend/build.gradle.kts`, `backend/settings.gradle.kts`, `backend/gradlew`, `backend/gradlew.bat`, `backend/gradle/wrapper/*`, `backend/src/main/java/com/shortly/ShortlyApplication.java`, `backend/src/main/resources/application.yml`, `backend/src/main/resources/application-local.yml`, `backend/src/main/resources/application-prod.yml` |
| **완료 조건** | `./gradlew build` 성공. 의존성: Spring Boot 3.x, MyBatis, PostgreSQL, Redis, Flyway, Lombok, MapStruct 포함. 프로필별 설정 분리 완료 |
| **난이도** | S |

### T-002: 프론트엔드 프로젝트 초기화

| 항목 | 내용 |
|------|------|
| **담당** | infra |
| **선행** | 없음 |
| **입력** | tech-spec.md § 프로젝트 구조 (프론트엔드) |
| **산출물** | `frontend/package.json`, `frontend/vite.config.ts`, `frontend/tsconfig.json`, `frontend/index.html`, `frontend/src/main.tsx`, `frontend/src/App.tsx`, 빈 디렉토리: `api/`, `components/`, `pages/`, `types/` |
| **완료 조건** | `npm install && npm run dev` 성공. Vite dev server → `localhost:8080` API 프록시 설정 완료. `npm run build` 에러 없음 |
| **난이도** | S |

### T-003: 로컬 인프라 (Docker Compose)

| 항목 | 내용 |
|------|------|
| **담당** | infra |
| **선행** | 없음 |
| **입력** | tech-spec.md § 기술 스택 (PostgreSQL, Redis) |
| **산출물** | `docker-compose.yml`, `.gitattributes`, `.gitignore` |
| **완료 조건** | `docker-compose up -d` 후 PostgreSQL(5432) psql 접속 성공, Redis(6379) ping 응답 확인. 헬스체크 설정 포함 (`pg_isready`, `redis-cli ping`). `.gitattributes`에 `* text=auto` + `*.java eol=lf` 포함 |
| **난이도** | S |

---

## Phase 2 — 기반 레이어 (Phase 1 완료 후, 동시 시작 가능)

### T-004: DB 마이그레이션 (Flyway)

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-001, T-003 |
| **입력** | tech-spec.md § DB 스키마 (urls, click_logs, url_blacklist DDL 전체) |
| **산출물** | `backend/src/main/resources/db/migration/V1__create_urls_table.sql`, `V2__create_click_logs_table.sql`, `V3__create_url_blacklist_table.sql` |
| **완료 조건** | 애플리케이션 기동 시 Flyway 자동 실행. psql로 3개 테이블 존재 확인. urls 테이블에 `uk_urls_short_code` UNIQUE 제약, `idx_urls_original_url_expires` partial index 존재 |
| **난이도** | S |

### T-005: 공통 응답 래퍼 + 예외 처리

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-001 |
| **입력** | tech-spec.md § API 기본 정보 (응답 형식), PRD § API 응답 형식 |
| **산출물** | `common/dto/ApiResponse.java`, `common/exception/ErrorCode.java`, `common/exception/BusinessException.java`, `common/exception/GlobalExceptionHandler.java` |
| **완료 조건** | `ApiResponse.success(data)`, `ApiResponse.error(message)` 정적 팩토리 동작. `ErrorCode`에 최소 `URL_NOT_FOUND(404)`, `INVALID_URL(400)`, `BLACKLISTED_URL(400)`, `RATE_LIMIT_EXCEEDED(429)` 포함. `GlobalExceptionHandler`가 `BusinessException` → JSON 응답 변환. 단위 테스트 통과 |
| **난이도** | S |

### T-006: Short Code 생성기

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-001 |
| **입력** | tech-spec.md § Short Code 생성 알고리즘 (Base62, 7자, SecureRandom) |
| **산출물** | `common/util/ShortCodeGenerator.java` |
| **완료 조건** | `generate()` 호출 시 `[a-zA-Z0-9]{7}` 패턴 코드 반환. 단위 테스트: 1만 건 생성 시 중복 0건, 정규식 매칭 100% |
| **난이도** | S |

### T-007: 프론트엔드 타입 + API 클라이언트

| 항목 | 내용 |
|------|------|
| **담당** | frontend |
| **선행** | T-002 |
| **입력** | tech-spec.md § API 엔드포인트 설계 (요청/응답 JSON 스펙 전체) |
| **산출물** | `frontend/src/types/url.ts`, `frontend/src/api/urlApi.ts` |
| **완료 조건** | 타입 정의: `ApiResponse<T>`, `UrlResponse`, `UrlCreateRequest`, `UrlStatsResponse`, `PageResponse<T>`. API 함수: `createUrl()`, `getUrls()`, `getUrl()`, `deleteUrl()`, `getStats()`. TypeScript 컴파일 에러 없음 |
| **난이도** | S |

---

## Phase 3 — 핵심 기능 구현 (Phase 2 완료 후, BE/FE 병렬)

### T-008: URL 엔티티 + MyBatis Mapper

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-004, T-005 |
| **입력** | tech-spec.md § DB 스키마 (urls 테이블), § 중복 URL 처리 |
| **산출물** | `url/entity/Url.java`, `url/mapper/UrlMapper.java`, `resources/mapper/UrlMapper.xml` |
| **완료 조건** | Mapper 메서드: `insert`, `findByShortCode`, `findByOriginalUrlAndExpiresAt`, `findAllActive(offset, size)`, `countAllActive()`, `deactivate(shortCode)`, `incrementClickCount(id)`. Testcontainers + PostgreSQL 기반 Mapper 테스트 전체 통과. `incrementClickCount`가 `click_count = click_count + 1` 쿼리 사용 확인 |
| **난이도** | M |

### T-009: URL 서비스

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-006, T-008 |
| **입력** | tech-spec.md § 중복 URL 처리, § 충돌 처리, § Blacklist 체크 시점, PRD § URL 유효성 검증 |
| **산출물** | `url/service/UrlService.java`, `url/dto/UrlCreateRequest.java`, `url/dto/UrlResponse.java` |
| **완료 조건** | 메서드: `createUrl`, `getUrl`, `getUrls`, `deactivateUrl`. 테스트 시나리오 통과: (1) 정상 생성 → shortCode 반환, (2) 동일 URL+만료일 → 기존 코드 반환, (3) 동일 URL+다른 만료일 → 새 코드 생성, (4) shortCode 충돌 → 재시도 후 성공, (5) 잘못된 URL 형식 → `INVALID_URL` 예외, (6) 블랙리스트 도메인 → `BLACKLISTED_URL` 예외, (7) 만료일 범위 초과(>365일) → 에러 |
| **난이도** | M |

### T-010: URL 컨트롤러

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-009 |
| **입력** | tech-spec.md § API 엔드포인트 (POST/GET/DELETE /api/v1/urls) |
| **산출물** | `url/controller/UrlController.java` |
| **완료 조건** | 엔드포인트 동작: `POST /api/v1/urls` → 201, `GET /api/v1/urls` → 200 (페이징), `GET /api/v1/urls/{shortCode}` → 200, `DELETE /api/v1/urls/{shortCode}` → 200. 에러: 없는 코드 → 404, 잘못된 입력 → 400. MockMvc 또는 통합 테스트 통과 |
| **난이도** | M |

### T-011: 공통 UI (레이아웃 + 에러 처리)

| 항목 | 내용 |
|------|------|
| **담당** | frontend |
| **선행** | T-007 |
| **입력** | PRD § 웹 UI (페이지 구성) |
| **산출물** | `frontend/src/components/Layout.tsx` (헤더, 네비게이션), `frontend/src/components/ErrorMessage.tsx` (에러 표시), `frontend/src/pages/NotFoundPage.tsx` (404), React Router 설정 (`/` → HomePage, `/dashboard` → DashboardPage, 그 외 → 404) |
| **완료 조건** | 공통 레이아웃 렌더링. 라우팅 동작 (존재하지 않는 경로 → 404 페이지). ErrorMessage 컴포넌트 재사용 가능 (props: message, type). `npm run build` 성공 |
| **난이도** | S |

### T-012: 클릭 로그 엔티티 + Mapper

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-004, T-005 |
| **입력** | tech-spec.md § DB 스키마 (click_logs 테이블) |
| **산출물** | `click/entity/ClickLog.java`, `click/mapper/ClickLogMapper.java`, `resources/mapper/ClickLogMapper.xml` |
| **완료 조건** | Mapper 메서드: `insert(ClickLog)`, `findDailyClicksByUrlId(urlId, days)`. 일별 집계 쿼리가 `GROUP BY DATE(clicked_at)` 사용. Testcontainers 테스트 통과 |
| **난이도** | S |

### T-013: 메인 페이지 (URL 단축 UI)

| 항목 | 내용 |
|------|------|
| **담당** | frontend |
| **선행** | T-011 |
| **입력** | tech-spec.md § API (POST /api/v1/urls 요청/응답), PRD § 유저 플로우 |
| **산출물** | `frontend/src/pages/HomePage.tsx`, `frontend/src/components/UrlForm.tsx`, `frontend/src/components/UrlResult.tsx` |
| **완료 조건** | URL 입력 + 만료일 선택 → 생성 버튼 → 단축 결과 표시. 클립보드 복사 버튼 동작. 에러 시 ErrorMessage 컴포넌트로 표시. 빈 상태 UI 처리 |
| **난이도** | M |

---

## Phase 4 — 리다이렉트 + 통계 + 대시보드 (Phase 3 완료 후, BE/FE 병렬)

### T-014: 클릭 로그 서비스 + 비동기 처리

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-008, T-012 |
| **입력** | tech-spec.md § 클릭 수 업데이트 (비동기, 원자적 증가) |
| **산출물** | `click/service/ClickLogService.java`, `@EnableAsync` 설정 |
| **완료 조건** | `logClick(urlId, ip, referer, userAgent)` 메서드가 `@Async`로 동작. 호출 시 click_logs INSERT + urls.click_count 원자적 증가 (`click_count + 1`). 테스트: 10건 동시 클릭 후 click_count = 10 확인 |
| **난이도** | M |

### T-015: 리다이렉트 컨트롤러

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-010, T-014 |
| **입력** | tech-spec.md § API (GET /{shortCode}), § 리다이렉트 캐시 흐름 (캐시 없이 DB 직접 버전) |
| **산출물** | `url/controller/RedirectController.java` |
| **완료 조건** | `GET /{shortCode}` → 302 + Location 헤더. 비동기로 클릭 로그 기록. 만료/비활성/없는 코드 → 404. 통합 테스트: 리다이렉트 후 click_count 증가 확인 |
| **난이도** | M |

### T-016: 클릭 통계 API

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-010, T-012 |
| **입력** | tech-spec.md § API (GET /api/v1/urls/{shortCode}/stats) |
| **산출물** | `url/dto/UrlStatsResponse.java`, `UrlController`에 stats 엔드포인트 추가 |
| **완료 조건** | `GET /api/v1/urls/{shortCode}/stats?days=30` → `{ totalClicks, dailyClicks: [{ date, count }] }`. 클릭 데이터 없는 경우 빈 배열 반환. 테스트: 여러 날짜에 클릭 데이터 삽입 후 집계 정확성 확인 |
| **난이도** | M |

### T-017: 대시보드 페이지 (목록 + 통계 UI)

| 항목 | 내용 |
|------|------|
| **담당** | frontend |
| **선행** | T-013 |
| **입력** | tech-spec.md § API (GET /api/v1/urls, GET .../stats, DELETE), PRD § 웹 UI |
| **산출물** | `frontend/src/pages/DashboardPage.tsx`, `frontend/src/components/UrlList.tsx`, `frontend/src/components/StatsChart.tsx` |
| **완료 조건** | URL 목록 테이블: shortCode, originalUrl, clickCount, expiresAt, 삭제 버튼. 페이징 동작 (이전/다음). 통계: URL 선택 시 일별 클릭 차트 렌더링. 삭제 후 목록 갱신. 데이터 없을 때 빈 상태 UI. 에러 시 ErrorMessage 컴포넌트 사용 |
| **난이도** | M |

---

## Phase 5 — 캐시 + Rate Limiting (Phase 4 BE 완료 후)

### T-018: Redis 캐시 서비스

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-015 |
| **입력** | tech-spec.md § 캐시 전략 (키 패턴, TTL, 캐시 값 구조) |
| **산출물** | `common/config/RedisConfig.java`, `url/service/UrlCacheService.java` |
| **완료 조건** | `get(shortCode)` → `{ originalUrl, expiresAt }` 또는 null. `put(shortCode, originalUrl, expiresAt)` → TTL 24시간으로 저장. `evict(shortCode)` → 키 삭제. Redis 연동 테스트: put → get → evict → get(null) 흐름 통과 |
| **난이도** | S |

### T-019: 리다이렉트에 캐시 적용

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-018 |
| **입력** | tech-spec.md § 리다이렉트 캐시 흐름 (HIT/MISS 분기), § 캐시 무효화 |
| **산출물** | `RedirectController.java` 수정, `UrlService.deactivateUrl()` 수정 (캐시 evict 추가) |
| **완료 조건** | 캐시 HIT + 유효 → 302 (DB 조회 없음). 캐시 HIT + 만료됨 → 캐시 삭제 + 404. 캐시 MISS → DB 조회 + 캐시 저장 + 302. URL 비활성화 시 캐시 즉시 삭제. 테스트: 각 시나리오 통과 |
| **난이도** | M |

### T-020: Rate Limiting

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-018 |
| **입력** | tech-spec.md § Rate Limiting (Redis INCR + EXPIRE, IP당 분당 10회) |
| **산출물** | `ratelimit/RateLimitService.java`, `ratelimit/RateLimitInterceptor.java`, `common/config/WebConfig.java` |
| **완료 조건** | `POST /api/v1/urls`에만 적용. IP당 60초 내 10회까지 허용, 11회째 → 429 `ApiResponse` 형식 응답. TTL 만료 후 다시 요청 가능. 인터셉터가 `WebConfig`에 등록. 테스트 통과 |
| **난이도** | M |

---

## Phase 6 — 통합 검증 (전체 완료 후)

### T-021: E2E 통합 테스트

| 항목 | 내용 |
|------|------|
| **담당** | backend |
| **선행** | T-017, T-019, T-020, T-016 |
| **입력** | PRD § 유저 플로우, tech-spec.md 전체 |
| **산출물** | `src/test/java/com/shortly/integration/ShortlyIntegrationTest.java` |
| **완료 조건** | Testcontainers (PostgreSQL + Redis) 기반 단일 테스트 클래스. 시나리오: (1) URL 생성 → 201 + shortCode 반환, (2) 리다이렉트 → 302 + Location 확인, (3) 다시 리다이렉트 → click_count = 2 확인, (4) 통계 조회 → totalClicks = 2 + dailyClicks 배열 확인, (5) URL 비활성화 → 200, (6) 리다이렉트 → 404, (7) Rate Limit: 11번 연속 생성 → 429 |
| **난이도** | M |

### T-022: 빌드 검증 + 정리

| 항목 | 내용 |
|------|------|
| **담당** | infra |
| **선행** | T-021 |
| **입력** | 전체 코드베이스 |
| **산출물** | 클린 빌드 상태의 프로젝트 |
| **완료 조건** | `./gradlew build` 전체 통과 (테스트 포함, 경고 0건). `cd frontend && npm run build` 성공. 미사용 import 없음. `.gitignore`에 build 산출물 포함 확인 |
| **난이도** | S |

---

## 병렬 실행 맵

```
Phase 1 ─ T-001 (BE init)     ─┐
           T-002 (FE init)     ─┤  ← 3개 동시
           T-003 (Docker)      ─┘
                                │
Phase 2 ─ T-004 (Flyway)      ─┤
           T-005 (예외처리)     ─┤  ← 4개 동시 (T-004는 T-001+T-003 필요)
           T-006 (ShortCode)   ─┤
           T-007 (FE 타입)     ─┘
                                │
Phase 3 ─ T-008 (URL Mapper)   ┐
           T-009 (URL Svc)      │  BE 순차
           T-010 (URL Ctrl)     │
           T-011 (FE 공통 UI)  ─┤  ← BE/FE 병렬
           T-012 (Click Mapper)─┤  ← T-008과 병렬 (둘 다 Phase 2만 의존)
           T-013 (FE 메인)     ─┘  ← T-011 이후
                                │
Phase 4 ─ T-014 (Click Svc)   ─┐
           T-015 (Redirect)     │  BE 순차/병렬
           T-016 (Stats API)   ─┤  ← T-015와 병렬 가능
           T-017 (FE 대시보드) ─┘  ← T-013 이후, BE와 병렬
                                │
Phase 5 ─ T-018 (Redis Svc)   ─┐
           T-019 (캐시 적용)    ─┤  ← T-019, T-020은 T-018 이후
           T-020 (Rate Limit)  ─┘
                                │
Phase 6 ─ T-021 (E2E 테스트)  ─┐
           T-022 (빌드 검증)   ─┘  ← 최종
```

## 에이전트 배치 예시

**에이전트 2명 (BE + FE) 병렬 운용 시:**

| 단계 | BE 에이전트 | FE 에이전트 |
|------|-------------|-------------|
| Phase 1 | T-001, T-003 | T-002 |
| Phase 2 | T-004, T-005, T-006 | T-007 |
| Phase 3 | T-008 → T-009 → T-010, T-012 | T-011 → T-013 |
| Phase 4 | T-014 → T-015, T-016 | T-017 |
| Phase 5 | T-018 → T-019, T-020 | (대기 또는 UI 폴리시) |
| Phase 6 | T-021, T-022 | T-022 (FE 빌드 검증) |

## 요약

| Phase | 태스크 | BE | FE | Infra | 난이도 분포 |
|-------|--------|----|----|-------|-------------|
| 1. 스캐폴딩 | 3 | 0 | 0 | 3 | S×3 |
| 2. 기반 레이어 | 4 | 3 | 1 | 0 | S×4 |
| 3. 핵심 기능 | 6 | 3 | 2 | 0 | M×2, S×4 |
| 4. 리다이렉트+통계 | 4 | 3 | 1 | 0 | M×4 |
| 5. 캐시+제한 | 3 | 3 | 0 | 0 | M×2, S×1 |
| 6. 통합 검증 | 2 | 1 | 0 | 1 | M×1, S×1 |
| **합계** | **22** | **13** | **4** | **5** | **S×9, M×13** |
