import type {
    ApiResponse,
    PageResponse,
    UrlCreateRequest,
    UrlCreateResponse,
    UrlResponse,
    UrlStatsResponse,
} from '../types/url';

const BASE_URL = '/api/v1';

async function request<T>(url: string, options?: RequestInit): Promise<ApiResponse<T>> {
    const response = await fetch(url, {
        headers: { 'Content-Type': 'application/json' },
        ...options,
    });
    return response.json() as Promise<ApiResponse<T>>;
}

export async function createUrl(data: UrlCreateRequest): Promise<ApiResponse<UrlCreateResponse>> {
    return request<UrlCreateResponse>(`${BASE_URL}/urls`, {
        method: 'POST',
        body: JSON.stringify(data),
    });
}

export async function getUrls(
    page: number = 0,
    size: number = 20,
    sort: string = 'createdAt,desc',
): Promise<ApiResponse<PageResponse<UrlResponse>>> {
    const params = new URLSearchParams({
        page: String(page),
        size: String(size),
        sort,
    });
    return request<PageResponse<UrlResponse>>(`${BASE_URL}/urls?${params}`);
}

export async function getUrl(shortCode: string): Promise<ApiResponse<UrlResponse>> {
    return request<UrlResponse>(`${BASE_URL}/urls/${shortCode}`);
}

export async function deleteUrl(shortCode: string): Promise<ApiResponse<null>> {
    return request<null>(`${BASE_URL}/urls/${shortCode}`, {
        method: 'DELETE',
    });
}

export async function getStats(
    shortCode: string,
    days: number = 30,
): Promise<ApiResponse<UrlStatsResponse>> {
    const params = new URLSearchParams({ days: String(days) });
    return request<UrlStatsResponse>(`${BASE_URL}/urls/${shortCode}/stats?${params}`);
}
