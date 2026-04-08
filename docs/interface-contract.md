# Shortly — Interface Contract (BE ↔ FE)

> **Single Source of Truth** — BE/FE 에이전트가 서로의 코드를 보지 않고 병렬 개발하기 위한 인터페이스 계약서.
> 양쪽 모두 이 문서를 기준으로 구현하고, 변경 시 이 문서를 먼저 수정한다.

---

## 1. 공통 규격

### 1.1 공통 응답 래퍼 — `ApiResponse<T>`

모든 API 응답은 아래 래퍼로 감싼다. 예외 없음.

```typescript
interface ApiResponse<T> {
    success: boolean;            // 요청 성공 여부
    data: T | null;              // 성공 시 데이터, 에러 시 null
    errorCode: string | null;    // 에러 시 머신용 코드 (§2 에러 코드표 참조), 성공 시 null
    message: string | null;      // 에러 시 사용자에게 보여줄 메시지, 성공 시 null (또는 안내 메시지)
}
```

**필드 용도 구분:**
- `errorCode` — FE가 에러 유형별 분기 로직에 사용 (머신용). 예: `"INVALID_URL"`, `"RATE_LIMIT_EXCEEDED"`
- `message` — 사용자에게 그대로 표시 가능한 한글 문구 (사람용)

**성공 예시:**
```json
{
    "success": true,
    "data": { "shortCode": "aB3x7Kp", "..." : "..." },
    "errorCode": null,
    "message": null
}
```

**에러 예시:**
```json
{
    "success": false,
    "data": null,
    "errorCode": "INVALID_URL",
    "message": "유효하지 않은 URL 형식입니다."
}
```

### 1.2 날짜/시간 형식

- 모든 날짜/시간 필드는 **ISO 8601** 형식을 사용한다.
- 타임존: **UTC** 기준으로 전송, 프론트엔드에서 로컬 타임존으로 변환하여 표시
- 형식: `yyyy-MM-dd'T'HH:mm:ss'Z'`
- 예시: `"2026-04-08T12:00:00Z"`, `"2026-07-07T00:00:00Z"`
- 날짜만 사용하는 필드 (통계 등): `yyyy-MM-dd` → `"2026-04-08"`

### 1.3 페이징 규격

**요청 파라미터:**

| 파라미터 | 타입 | 기본값 | 제약조건 | 설명 |
|----------|------|--------|----------|------|
| `page` | int | `0` | >= 0 | 0-based 페이지 번호 |
| `size` | int | `20` | 1 ~ 100 | 페이지당 항목 수 |
| `sort` | string | `createdAt,desc` | `{field},{direction}` | 정렬 기준 |

**허용 정렬 필드:** `createdAt`, `clickCount`, `expiresAt`
**허용 정렬 방향:** `asc`, `desc`

**응답 구조 — `PageResponse<T>`:**

```typescript
interface PageResponse<T> {
    content: T[];          // 현재 페이지 데이터
    page: number;          // 현재 페이지 번호 (0-based)
    size: number;          // 페이지 크기
    totalElements: number; // 전체 항목 수
    totalPages: number;    // 전체 페이지 수
}
```

### 1.4 CORS 설정

| 항목 | 값 |
|------|-----|
| Allowed Origins | `http://localhost:5173` (Vite dev), 운영 도메인 (환경변수) |
| Allowed Methods | `GET`, `POST`, `DELETE`, `OPTIONS` |
| Allowed Headers | `Content-Type` |
| Allow Credentials | `false` |
| Max Age | `3600` (1시간) |

### 1.5 Content-Type

- 요청: `application/json; charset=UTF-8`
- 응답: `application/json; charset=UTF-8`

---

## 2. 공통 에러 코드표

모든 에러 응답은 아래 코드를 기준으로 한다. `message`는 한글로 사용자에게 표시 가능한 문구.

| HTTP 상태 | errorCode | message | 발생 조건 |
|-----------|-----------|---------|-----------|
| 400 | `INVALID_URL` | 유효하지 않은 URL 형식입니다. | URL 형식 불일치, 빈 값, 프로토콜 누락 |
| 400 | `URL_TOO_LONG` | URL은 2048자를 초과할 수 없습니다. | originalUrl 길이 초과 |
| 400 | `INVALID_EXPIRY` | 만료일은 1일 이상 365일 이하로 설정해주세요. | expiresInDays 범위 초과 |
| 400 | `BLACKLISTED_URL` | 차단된 도메인입니다. | 블랙리스트 도메인 |
| 400 | `INVALID_PARAMETER` | 잘못된 요청 파라미터입니다. | page/size/sort 등 파라미터 오류 |
| 404 | `URL_NOT_FOUND` | 존재하지 않는 URL입니다. | shortCode에 해당하는 활성 URL 없음 |
| 429 | `RATE_LIMIT_EXCEEDED` | 요청이 너무 많습니다. 잠시 후 다시 시도해주세요. | IP당 분당 10회 초과 |
| 500 | `INTERNAL_ERROR` | 서버 오류가 발생했습니다. | 예상치 못한 서버 에러 |

**에러 응답 형식:**
```json
{
    "success": false,
    "data": null,
    "errorCode": "INVALID_URL",
    "message": "유효하지 않은 URL 형식입니다."
}
```

**FE 에러 처리 규칙:**
1. `success === false`이면 에러 처리 진입
2. `errorCode`로 에러 유형별 분기 (예: `RATE_LIMIT_EXCEEDED` → 재시도 카운트다운, `INVALID_URL` → 입력 필드 하이라이트)
3. 분기가 불필요한 에러는 `message`를 그대로 사용자에게 표시
4. `errorCode`가 FE에서 알 수 없는 값이면 `message` 표시로 폴백

---

## 3. API 엔드포인트

### 3.1 POST `/api/v1/urls` — URL 단축 생성

**Request:**

| 필드 | 타입 | 필수 | 제약조건 | 예시 |
|------|------|------|----------|------|
| `originalUrl` | string | O | 1~2048자, `http://` 또는 `https://`로 시작 | `"https://example.com/very/long/path?q=1"` |
| `expiresInDays` | integer | X | 1~365, 기본값 90 | `90` |

**Response — 201 Created:**

```typescript
interface UrlResponse {
    shortCode: string;     // "aB3x7Kp"
    shortUrl: string;      // "http://localhost:8080/aB3x7Kp"
    originalUrl: string;   // "https://example.com/very/long/path?q=1"
    expiresAt: string;     // "2026-07-07T00:00:00Z"
    createdAt: string;     // "2026-04-08T12:00:00Z"
}
```

```json
{
    "success": true,
    "data": {
        "shortCode": "aB3x7Kp",
        "shortUrl": "http://localhost:8080/aB3x7Kp",
        "originalUrl": "https://example.com/very/long/path?q=1",
        "expiresAt": "2026-07-07T00:00:00Z",
        "createdAt": "2026-04-08T12:00:00Z"
    },
    "errorCode": null,
    "message": null
}
```

**에러 응답:**

| 상태 | errorCode | 조건 | message |
|------|-----------|------|---------|
| 400 | `INVALID_URL` | originalUrl 누락 또는 빈 값 | 유효하지 않은 URL 형식입니다. |
| 400 | `INVALID_URL` | originalUrl이 http/https로 시작하지 않음 | 유효하지 않은 URL 형식입니다. |
| 400 | `URL_TOO_LONG` | originalUrl > 2048자 | URL은 2048자를 초과할 수 없습니다. |
| 400 | `INVALID_EXPIRY` | expiresInDays < 1 또는 > 365 | 만료일은 1일 이상 365일 이하로 설정해주세요. |
| 400 | `BLACKLISTED_URL` | 블랙리스트 도메인 | 차단된 도메인입니다. |
| 429 | `RATE_LIMIT_EXCEEDED` | Rate Limit 초과 | 요청이 너무 많습니다. 잠시 후 다시 시도해주세요. |

**curl 예시:**

```bash
# 성공
curl -X POST http://localhost:8080/api/v1/urls \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://example.com/very/long/path?q=1", "expiresInDays": 90}'

# 만료일 지정
curl -X POST http://localhost:8080/api/v1/urls \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://example.com/page", "expiresInDays": 30}'

# 에러 — 잘못된 URL
curl -X POST http://localhost:8080/api/v1/urls \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "not-a-url"}'
```

---

### 3.2 GET `/{shortCode}` — 리다이렉트

> 이 엔드포인트는 API가 아닌 리다이렉트 전용. JSON 응답이 아님.

**Request:**

| 파라미터 | 위치 | 타입 | 제약조건 | 예시 |
|----------|------|------|----------|------|
| `shortCode` | path | string | `[a-zA-Z0-9]{7}` | `aB3x7Kp` |

**Response — 302 Found:**

```
HTTP/1.1 302 Found
Location: https://example.com/very/long/path?q=1
```

**Response — 404 Not Found:**

존재하지 않는 코드, 만료된 URL, 비활성화된 URL 모두 404.

```json
{
    "success": false,
    "data": null,
    "errorCode": "URL_NOT_FOUND",
    "message": "존재하지 않는 URL입니다."
}
```

**curl 예시:**

```bash
# 리다이렉트 (따라가지 않고 헤더 확인)
curl -I http://localhost:8080/aB3x7Kp

# 리다이렉트 (따라감)
curl -L http://localhost:8080/aB3x7Kp

# 없는 코드
curl -I http://localhost:8080/XXXXXXX
```

> FE에서 이 엔드포인트를 직접 호출하지 않는다. 사용자가 브라우저에서 단축 URL을 클릭하면 서버가 리다이렉트 처리.

---

### 3.3 GET `/api/v1/urls` — URL 목록 조회

**Request:**

| 파라미터 | 위치 | 타입 | 필수 | 기본값 | 제약조건 | 예시 |
|----------|------|------|------|--------|----------|------|
| `page` | query | int | X | `0` | >= 0 | `0` |
| `size` | query | int | X | `20` | 1~100 | `20` |
| `sort` | query | string | X | `createdAt,desc` | §1.3 참조 | `clickCount,desc` |

**Response — 200 OK:**

```typescript
interface UrlListItem {
    shortCode: string;     // "aB3x7Kp"
    shortUrl: string;      // "http://localhost:8080/aB3x7Kp"
    originalUrl: string;   // "https://example.com/..."
    clickCount: number;    // 142
    isActive: boolean;     // true
    expiresAt: string;     // "2026-07-07T00:00:00Z"
    createdAt: string;     // "2026-04-08T12:00:00Z"
}
```

```json
{
    "success": true,
    "data": {
        "content": [
            {
                "shortCode": "aB3x7Kp",
                "shortUrl": "http://localhost:8080/aB3x7Kp",
                "originalUrl": "https://example.com/very/long/path?q=1",
                "clickCount": 142,
                "isActive": true,
                "expiresAt": "2026-07-07T00:00:00Z",
                "createdAt": "2026-04-08T12:00:00Z"
            }
        ],
        "page": 0,
        "size": 20,
        "totalElements": 58,
        "totalPages": 3
    },
    "errorCode": null,
    "message": null
}
```

**빈 목록 응답:**

```json
{
    "success": true,
    "data": {
        "content": [],
        "page": 0,
        "size": 20,
        "totalElements": 0,
        "totalPages": 0
    },
    "errorCode": null,
    "message": null
}
```

**에러 응답:**

| 상태 | errorCode | 조건 | message |
|------|-----------|------|---------|
| 400 | `INVALID_PARAMETER` | page < 0 또는 size 범위 초과 | 잘못된 요청 파라미터입니다. |

**curl 예시:**

```bash
# 기본 조회
curl http://localhost:8080/api/v1/urls

# 페이징
curl "http://localhost:8080/api/v1/urls?page=1&size=10"

# 클릭 수 많은 순 정렬
curl "http://localhost:8080/api/v1/urls?sort=clickCount,desc"
```

---

### 3.4 GET `/api/v1/urls/{shortCode}` — URL 상세 조회

**Request:**

| 파라미터 | 위치 | 타입 | 제약조건 | 예시 |
|----------|------|------|----------|------|
| `shortCode` | path | string | `[a-zA-Z0-9]{7}` | `aB3x7Kp` |

**Response — 200 OK:**

```json
{
    "success": true,
    "data": {
        "shortCode": "aB3x7Kp",
        "shortUrl": "http://localhost:8080/aB3x7Kp",
        "originalUrl": "https://example.com/very/long/path?q=1",
        "clickCount": 142,
        "isActive": true,
        "expiresAt": "2026-07-07T00:00:00Z",
        "createdAt": "2026-04-08T12:00:00Z"
    },
    "errorCode": null,
    "message": null
}
```

**에러 응답:**

| 상태 | errorCode | 조건 | message |
|------|-----------|------|---------|
| 404 | `URL_NOT_FOUND` | shortCode 없음 또는 비활성 | 존재하지 않는 URL입니다. |

**curl 예시:**

```bash
curl http://localhost:8080/api/v1/urls/aB3x7Kp
```

---

### 3.5 DELETE `/api/v1/urls/{shortCode}` — URL 비활성화

**Request:**

| 파라미터 | 위치 | 타입 | 제약조건 | 예시 |
|----------|------|------|----------|------|
| `shortCode` | path | string | `[a-zA-Z0-9]{7}` | `aB3x7Kp` |

**Response — 200 OK:**

```json
{
    "success": true,
    "data": null,
    "errorCode": null,
    "message": "URL이 비활성화되었습니다."
}
```

**에러 응답:**

| 상태 | errorCode | 조건 | message |
|------|-----------|------|---------|
| 404 | `URL_NOT_FOUND` | shortCode 없음 또는 이미 비활성 | 존재하지 않는 URL입니다. |

**curl 예시:**

```bash
curl -X DELETE http://localhost:8080/api/v1/urls/aB3x7Kp
```

> 비활성화 후 해당 shortCode로 리다이렉트 시 404 반환.
> 비활성화는 soft delete — DB에서 `is_active = false`로 변경.

---

### 3.6 GET `/api/v1/urls/{shortCode}/stats` — 클릭 통계 조회

**Request:**

| 파라미터 | 위치 | 타입 | 필수 | 기본값 | 제약조건 | 예시 |
|----------|------|------|------|--------|----------|------|
| `shortCode` | path | string | O | - | `[a-zA-Z0-9]{7}` | `aB3x7Kp` |
| `days` | query | int | X | `30` | 1~90 | `7` |

**Response — 200 OK:**

```typescript
interface DailyClick {
    date: string;    // "2026-04-08" (yyyy-MM-dd)
    count: number;   // 23
}

interface UrlStatsResponse {
    shortCode: string;         // "aB3x7Kp"
    totalClicks: number;       // 142
    dailyClicks: DailyClick[]; // 최근 N일, 날짜 내림차순
}
```

```json
{
    "success": true,
    "data": {
        "shortCode": "aB3x7Kp",
        "totalClicks": 142,
        "dailyClicks": [
            { "date": "2026-04-08", "count": 23 },
            { "date": "2026-04-07", "count": 18 },
            { "date": "2026-04-06", "count": 31 },
            { "date": "2026-04-05", "count": 0 },
            { "date": "2026-04-04", "count": 12 }
        ]
    },
    "errorCode": null,
    "message": null
}
```

**클릭 없는 경우:**

```json
{
    "success": true,
    "data": {
        "shortCode": "xY9mN2q",
        "totalClicks": 0,
        "dailyClicks": []
    },
    "errorCode": null,
    "message": null
}
```

**에러 응답:**

| 상태 | errorCode | 조건 | message |
|------|-----------|------|---------|
| 400 | `INVALID_PARAMETER` | days < 1 또는 > 90 | 잘못된 요청 파라미터입니다. |
| 404 | `URL_NOT_FOUND` | shortCode 없음 또는 비활성 | 존재하지 않는 URL입니다. |

**curl 예시:**

```bash
# 최근 30일 (기본)
curl http://localhost:8080/api/v1/urls/aB3x7Kp/stats

# 최근 7일
curl "http://localhost:8080/api/v1/urls/aB3x7Kp/stats?days=7"
```

> `dailyClicks`는 클릭이 0인 날도 포함하여 연속된 날짜 배열로 반환한다.
> FE에서 차트 렌더링 시 빈 날짜를 채울 필요가 없도록.

---

## 4. FE 타입 정의 요약

아래는 FE에서 사용할 전체 타입 정의. `frontend/src/types/url.ts`에 구현.

```typescript
// --- 공통 ---

interface ApiResponse<T> {
    success: boolean;
    data: T | null;
    errorCode: string | null;
    message: string | null;
}

interface PageResponse<T> {
    content: T[];
    page: number;
    size: number;
    totalElements: number;
    totalPages: number;
}

// --- URL ---

interface UrlCreateRequest {
    originalUrl: string;
    expiresInDays?: number;  // 기본 90
}

interface UrlResponse {
    shortCode: string;
    shortUrl: string;
    originalUrl: string;
    clickCount: number;
    isActive: boolean;
    expiresAt: string;
    createdAt: string;
}

// POST /api/v1/urls 응답에서는 clickCount, isActive 없음
interface UrlCreateResponse {
    shortCode: string;
    shortUrl: string;
    originalUrl: string;
    expiresAt: string;
    createdAt: string;
}

// --- 통계 ---

interface DailyClick {
    date: string;    // "yyyy-MM-dd"
    count: number;
}

interface UrlStatsResponse {
    shortCode: string;
    totalClicks: number;
    dailyClicks: DailyClick[];
}
```

---

## 5. BE 구현 체크리스트

BE 에이전트가 구현 완료 후 자가 검증할 항목:

- [ ] 모든 응답이 `ApiResponse<T>` 래퍼로 감싸져 있는가
- [ ] 날짜 필드가 ISO 8601 UTC (`Z` 접미사) 형식인가
- [ ] 에러 응답에 `errorCode` 필드가 포함되어 있고, 에러 코드표와 일치하는가
- [ ] 성공 응답의 `errorCode`가 `null`인가
- [ ] 페이징 응답이 `PageResponse<T>` 구조를 따르는가
- [ ] CORS가 `localhost:5173`을 허용하는가
- [ ] `shortUrl` 필드가 서버의 base URL + shortCode로 구성되는가
- [ ] 통계 `dailyClicks`에 클릭 0인 날도 포함되는가

## 6. FE 구현 체크리스트

FE 에이전트가 구현 완료 후 자가 검증할 항목:

- [ ] API 응답에서 `success === false`일 때 `errorCode`로 분기하고 `message`를 표시하는가
- [ ] 알 수 없는 `errorCode`일 때 `message` 표시로 폴백하는가
- [ ] `RATE_LIMIT_EXCEEDED` 시 재시도 안내를 보여주는가
- [ ] `INVALID_URL` 시 입력 필드 하이라이트를 하는가
- [ ] 날짜 표시 시 UTC → 로컬 타임존 변환을 하는가
- [ ] 페이징 파라미터가 0-based page로 전송되는가
- [ ] 빈 목록/빈 통계 데이터에 대한 빈 상태 UI가 있는가
- [ ] 클립보드 복사 시 `shortUrl` 필드 값을 사용하는가
