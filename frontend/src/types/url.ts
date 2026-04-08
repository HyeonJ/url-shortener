// --- 공통 ---

export interface ApiResponse<T> {
    success: boolean;
    data: T | null;
    errorCode: string | null;
    message: string | null;
}

export interface PageResponse<T> {
    content: T[];
    page: number;
    size: number;
    totalElements: number;
    totalPages: number;
}

// --- URL ---

export interface UrlCreateRequest {
    originalUrl: string;
    expiresInDays?: number; // 기본 90
}

export interface UrlResponse {
    shortCode: string;
    shortUrl: string;
    originalUrl: string;
    clickCount: number;
    isActive: boolean;
    expiresAt: string;
    createdAt: string;
}

// POST /api/v1/urls 응답에서는 clickCount, isActive 없음
export interface UrlCreateResponse {
    shortCode: string;
    shortUrl: string;
    originalUrl: string;
    expiresAt: string;
    createdAt: string;
}

// --- 통계 ---

export interface DailyClick {
    date: string; // "yyyy-MM-dd"
    count: number;
}

export interface UrlStatsResponse {
    shortCode: string;
    totalClicks: number;
    dailyClicks: DailyClick[];
}
