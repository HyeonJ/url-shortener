# Shortly — 기술 스펙 (Tech Spec)

> PRD 기반 기술 설계 문서. v1 범위에 해당하는 내용만 다룬다.

---

## 1. Short Code 생성 알고리즘

### 방식: Base62 랜덤 (7자)

`[a-zA-Z0-9]` 62개 문자로 구성된 7자리 랜덤 코드를 생성한다.

- 조합 수: 62^7 = **약 3.5조 개** — 하루 1만 건 기준 수십만 년 사용 가능
- `SecureRandom`을 사용하여 예측 불가능한 코드 생성

```
예시: https://shortly.app/aB3x7Kp
```

### 해시 기반을 선택하지 않은 이유

| 비교 항목 | Base62 랜덤 | 해시 기반 (SHA-256 → Base62) |
|-----------|-------------|------------------------------|
| 구현 복잡도 | 낮음 | 중간 (해시 + 자르기 + 충돌 처리) |
| 코드 길이 제어 | 자유로움 | 해시 잘라야 함 |
| 같은 URL → 같은 코드 | X (별도 중복 체크) | O (자연스럽게 보장) |
| 충돌 확률 | 극히 낮음 | 해시 잘라내면 비슷 |

PRD에서 "만료일이 다르면 별도 코드 생성"으로 정의했으므로, 같은 URL이 항상 같은 코드를 반환할 필요가 없다. 랜덤 방식이 더 단순하고 유연하다.

### 충돌 처리

1. 코드 생성 후 DB INSERT 시도
2. `short_code` 컬럼에 UNIQUE 제약 → 충돌 시 `DataIntegrityViolationException` 발생
3. 충돌 발생 시 새 코드 생성 후 재시도 (최대 3회)
4. 3회 초과 시 500 에러 반환 (현실적으로 발생 불가)

### 중복 URL 처리

- URL 생성 요청 시 `original_url + expires_at` 조합으로 기존 레코드 조회
- 활성 상태인 기존 코드가 있으면 해당 코드 반환
- 없으면 새 코드 생성

---

## 2. DB 스키마

### urls 테이블

```sql
CREATE TABLE urls (
    id          BIGSERIAL       PRIMARY KEY,
    short_code  VARCHAR(10)     NOT NULL,
    original_url VARCHAR(2048)  NOT NULL,
    click_count BIGINT          NOT NULL DEFAULT 0,
    is_active   BOOLEAN         NOT NULL DEFAULT TRUE,
    expires_at  TIMESTAMP       NOT NULL,
    created_at  TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP       NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_urls_short_code UNIQUE (short_code)
);

CREATE INDEX idx_urls_original_url_expires ON urls (original_url, expires_at) WHERE is_active = TRUE;
CREATE INDEX idx_urls_expires_at ON urls (expires_at) WHERE is_active = TRUE;
```

**설계 결정:**
- `click_count`를 urls 테이블에 비정규화 — 총 클릭 수 조회 시 click_logs 집계 불필요
- `is_active`로 soft delete 구현
- `original_url`에 partial index — 중복 URL 조회 성능 확보
- `expires_at` 인덱스 — 만료 URL 정리 배치에 활용

### click_logs 테이블

```sql
CREATE TABLE click_logs (
    id          BIGSERIAL       PRIMARY KEY,
    url_id      BIGINT          NOT NULL,
    clicked_at  TIMESTAMP       NOT NULL DEFAULT NOW(),
    ip_address  VARCHAR(45),
    referer     VARCHAR(2048),
    user_agent  VARCHAR(512),

    CONSTRAINT fk_click_logs_url_id FOREIGN KEY (url_id) REFERENCES urls(id)
);

CREATE INDEX idx_click_logs_url_id_clicked_at ON click_logs (url_id, clicked_at);
```

**설계 결정:**
- 일별 클릭 추이 조회를 위해 `(url_id, clicked_at)` 복합 인덱스
- `ip_address`는 IPv6 대응으로 45자
- `referer`, `user_agent`는 v1에서 저장만 하고 Nice-to-have 상세 통계에서 활용

### url_blacklist 테이블

```sql
CREATE TABLE url_blacklist (
    id          BIGSERIAL       PRIMARY KEY,
    domain      VARCHAR(255)    NOT NULL,
    reason      VARCHAR(500),
    created_at  TIMESTAMP       NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_blacklist_domain UNIQUE (domain)
);
```

### Blacklist 체크 시점

- **URL 생성 시**: 원본 URL의 도메인을 blacklist와 대조 → 차단 시 400 에러
- **리다이렉트 시**: 체크하지 않음. 생성 시점에 이미 검증했고, 리다이렉트 성능(p99 < 100ms)을 지키기 위해 추가 조회를 넣지 않는다
- blacklist에 새 도메인이 추가되면, 기존 URL 중 해당 도메인을 가진 것을 비활성화하는 배치를 별도로 돌린다

### Flyway 마이그레이션 파일 구조

```
resources/db/migration/
├── V1__create_urls_table.sql
├── V2__create_click_logs_table.sql
└── V3__create_url_blacklist_table.sql
```

---

## 3. API 엔드포인트 설계

### 기본 정보

- Base URL: `/api/v1`
- Content-Type: `application/json`
- 응답 형식: `{ "success": true/false, "data": {...}, "errorCode": "...", "message": "..." }` (상세 규격은 interface-contract.md §1.1 참조)

### 엔드포인트 목록

| Method | Path | 설명 |
|--------|------|------|
| POST | `/api/v1/urls` | URL 단축 생성 |
| GET | `/{shortCode}` | 리다이렉트 (API 밖) |
| GET | `/api/v1/urls` | URL 목록 조회 |
| GET | `/api/v1/urls/{shortCode}` | URL 상세 조회 |
| DELETE | `/api/v1/urls/{shortCode}` | URL 비활성화 |
| GET | `/api/v1/urls/{shortCode}/stats` | 클릭 통계 조회 |

---

### POST `/api/v1/urls` — URL 단축 생성

**Request:**
```json
{
    "originalUrl": "https://example.com/very/long/path?param=value",
    "expiresInDays": 90
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| originalUrl | String | O | 단축할 원본 URL (최대 2048자) |
| expiresInDays | Integer | X | 만료일 (기본 90, 최대 365) |

**Response (201 Created):**
```json
{
    "success": true,
    "data": {
        "shortCode": "aB3x7Kp",
        "shortUrl": "https://shortly.app/aB3x7Kp",
        "originalUrl": "https://example.com/very/long/path?param=value",
        "expiresAt": "2026-07-07T00:00:00",
        "createdAt": "2026-04-08T12:00:00"
    }
}
```

**에러 케이스:**
- 400: URL 형식 불일치, 빈 값, 만료일 범위 초과
- 400: 블랙리스트 도메인
- 429: Rate Limit 초과

---

### GET `/{shortCode}` — 리다이렉트

- **302 Found** → `Location: {originalUrl}`
- 302를 사용하는 이유: 301(영구)은 브라우저가 캐싱하여 통계 수집이 불가능
- 만료/비활성 URL → **404 Not Found**

---

### GET `/api/v1/urls` — URL 목록 조회

**Query Parameters:**

| 파라미터 | 타입 | 기본값 | 설명 |
|----------|------|--------|------|
| page | int | 0 | 페이지 번호 |
| size | int | 20 | 페이지 크기 (최대 100) |
| sort | String | createdAt,desc | 정렬 기준 |

**Response (200 OK):**
```json
{
    "success": true,
    "data": {
        "content": [
            {
                "shortCode": "aB3x7Kp",
                "shortUrl": "https://shortly.app/aB3x7Kp",
                "originalUrl": "https://example.com/...",
                "clickCount": 142,
                "isActive": true,
                "expiresAt": "2026-07-07T00:00:00",
                "createdAt": "2026-04-08T12:00:00"
            }
        ],
        "page": 0,
        "size": 20,
        "totalElements": 58,
        "totalPages": 3
    }
}
```

---

### GET `/api/v1/urls/{shortCode}` — URL 상세 조회

**Response (200 OK):**
```json
{
    "success": true,
    "data": {
        "shortCode": "aB3x7Kp",
        "shortUrl": "https://shortly.app/aB3x7Kp",
        "originalUrl": "https://example.com/...",
        "clickCount": 142,
        "isActive": true,
        "expiresAt": "2026-07-07T00:00:00",
        "createdAt": "2026-04-08T12:00:00"
    }
}
```

---

### DELETE `/api/v1/urls/{shortCode}` — URL 비활성화

**Response (200 OK):**
```json
{
    "success": true,
    "data": null,
    "message": "URL이 비활성화되었습니다."
}
```

---

### GET `/api/v1/urls/{shortCode}/stats` — 클릭 통계

**Query Parameters:**

| 파라미터 | 타입 | 기본값 | 설명 |
|----------|------|--------|------|
| days | int | 30 | 조회 기간 (최대 90) |

**Response (200 OK):**
```json
{
    "success": true,
    "data": {
        "shortCode": "aB3x7Kp",
        "totalClicks": 142,
        "dailyClicks": [
            { "date": "2026-04-08", "count": 23 },
            { "date": "2026-04-07", "count": 18 },
            { "date": "2026-04-06", "count": 31 }
        ]
    }
}
```

---

## 4. 캐시 전략

### 캐싱 대상

| 키 패턴 | 값 | TTL | 용도 |
|---------|-----|-----|------|
| `url:{shortCode}` | `{ originalUrl, expiresAt }` | 24시간 | 리다이렉트 조회 |
| `rate:{ip}` | 요청 횟수 | 1분 | Rate Limiting |

### 리다이렉트 캐시 흐름

```
GET /{shortCode}
  → Redis 조회 (url:aB3x7Kp)
    → HIT  → expiresAt 체크
      → 만료됨 → 캐시 삭제 + 404
      → 유효   → 302 리다이렉트 + 비동기 클릭 로그 기록
    → MISS → DB 조회
      → 존재 + 활성 + 미만료 → Redis 저장 + 302 리다이렉트 + 비동기 클릭 로그 기록
      → 없음 / 비활성 / 만료 → 404
```

### 캐시 무효화

- URL 비활성화(DELETE) 시 해당 키 즉시 삭제
- 캐시에 `expiresAt`을 포함하므로, 캐시 HIT 시에도 만료 여부를 검증한다 — 비활성화 누락 시에도 안전
- URL 만료 시 배치가 Redis 키 삭제 (또는 TTL 자연 만료에 위임)

### 클릭 수 업데이트

- 클릭 발생 시 `click_logs`에 INSERT + `urls.click_count`를 UPDATE
- 두 작업 모두 `@Async`로 비동기 처리 — 리다이렉트 응답 지연 방지
- **동시성 처리**: `UPDATE urls SET click_count = click_count + 1 WHERE id = ?` — DB 레벨 원자적 증가로 lost update 방지. 애플리케이션에서 read → +1 → write 하지 않는다

### Rate Limiting

- Redis `INCR` + `EXPIRE` 조합
- 키: `rate:{clientIp}`, TTL: 60초
- 값이 10 초과 시 429 응답

---

## 5. 프로젝트 구조

### 백엔드 (Spring Boot)

```
src/main/java/com/shortly/
├── ShortlyApplication.java
│
├── common/
│   ├── config/              # Redis, MyBatis, Web 설정
│   │   ├── RedisConfig.java
│   │   └── WebConfig.java
│   ├── dto/
│   │   └── ApiResponse.java # 공통 응답 래퍼
│   ├── exception/
│   │   ├── BusinessException.java
│   │   ├── ErrorCode.java
│   │   └── GlobalExceptionHandler.java
│   └── util/
│       └── ShortCodeGenerator.java
│
├── url/
│   ├── controller/
│   │   ├── RedirectController.java   # GET /{shortCode} 리다이렉트
│   │   └── UrlController.java        # /api/v1/urls CRUD
│   ├── dto/
│   │   ├── UrlCreateRequest.java
│   │   ├── UrlResponse.java
│   │   └── UrlStatsResponse.java
│   ├── entity/
│   │   └── Url.java
│   ├── mapper/
│   │   └── UrlMapper.java            # MyBatis Mapper 인터페이스
│   └── service/
│       ├── UrlService.java
│       └── UrlCacheService.java
│
├── click/
│   ├── entity/
│   │   └── ClickLog.java
│   ├── mapper/
│   │   └── ClickLogMapper.java
│   └── service/
│       └── ClickLogService.java
│
└── ratelimit/
    ├── RateLimitInterceptor.java
    └── RateLimitService.java

src/main/resources/
├── application.yml
├── application-local.yml
├── application-prod.yml
├── mapper/
│   ├── UrlMapper.xml
│   └── ClickLogMapper.xml
└── db/migration/
    ├── V1__create_urls_table.sql
    ├── V2__create_click_logs_table.sql
    └── V3__create_url_blacklist_table.sql

src/test/java/com/shortly/
├── url/
│   ├── controller/UrlControllerTest.java
│   ├── service/UrlServiceTest.java
│   └── mapper/UrlMapperTest.java
└── click/
    └── service/ClickLogServiceTest.java
```

### 프론트엔드 (React)

```
frontend/
├── index.html
├── package.json
├── vite.config.ts
├── tsconfig.json
└── src/
    ├── main.tsx
    ├── App.tsx
    ├── api/
    │   └── urlApi.ts            # API 호출 함수
    ├── components/
    │   ├── UrlForm.tsx          # URL 입력 폼
    │   ├── UrlResult.tsx        # 단축 결과 + 복사 버튼
    │   ├── UrlList.tsx          # URL 목록 테이블
    │   └── StatsChart.tsx       # 일별 클릭 차트
    ├── pages/
    │   ├── HomePage.tsx         # URL 단축 메인
    │   └── DashboardPage.tsx    # 목록 + 통계
    └── types/
        └── url.ts               # 타입 정의
```

### 빌드/배포 구조

```
url-shortener/
├── docs/
│   ├── PRD.md
│   └── tech-spec.md
├── backend/                     # Spring Boot 프로젝트 루트
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   ├── gradlew / gradlew.bat
│   └── src/
├── frontend/                    # React 프로젝트 루트
│   ├── package.json
│   └── src/
├── docker-compose.yml           # PostgreSQL + Redis 로컬 개발용
└── .gitattributes
```

---

## 6. 기술 결정 요약

| 결정 | 선택 | 이유 |
|------|------|------|
| Short Code 방식 | Base62 랜덤 7자 | 단순하고 충돌 확률 무시 가능 |
| 리다이렉트 상태 코드 | 302 | 301은 브라우저 캐싱으로 통계 수집 불가 |
| 클릭 수 저장 | 비정규화 (urls.click_count) | 목록 조회 시 매번 JOIN/집계 방지 |
| 클릭 로그 기록 | @Async 비동기 | 리다이렉트 응답 속도에 영향 없도록 |
| 캐시 TTL | 24시간 | 자주 접근되는 URL은 캐시 히트, 비활성 URL은 자연 만료 |
| 캐시 값 구조 | originalUrl + expiresAt | 캐시 HIT 시에도 만료 검증 가능 |
| click_count 증가 | DB 원자적 증가 | `click_count + 1` 쿼리로 lost update 방지 |
| Blacklist 체크 | 생성 시만 | 리다이렉트 성능 보호, 신규 차단은 배치로 소급 처리 |
| 프로젝트 분리 | backend / frontend 디렉토리 | 빌드 독립성, 추후 별도 배포 가능 |
