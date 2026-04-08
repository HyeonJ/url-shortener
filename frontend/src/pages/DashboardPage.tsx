import { useEffect, useState, useCallback } from 'react';
import type { PageResponse, UrlResponse } from '../types/url';
import { getUrls } from '../api/urlApi';
import UrlList from '../components/UrlList';
import StatsChart from '../components/StatsChart';
import ErrorMessage from '../components/ErrorMessage';
import { useTheme } from '../theme';

function DashboardPage() {
    const { t } = useTheme();
    const [page, setPage] = useState<PageResponse<UrlResponse> | null>(null);
    const [currentPage, setCurrentPage] = useState(0);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [selectedShortCode, setSelectedShortCode] = useState<string | null>(null);

    const fetchUrls = useCallback(async (pageNum: number) => {
        setLoading(true);
        setError(null);
        try {
            const res = await getUrls(pageNum);
            if (!res.success) {
                setError(res.message ?? 'URL 목록을 불러올 수 없습니다.');
                return;
            }
            setPage(res.data);
        } catch {
            setError('서버 오류가 발생했습니다.');
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        fetchUrls(currentPage);
    }, [currentPage, fetchUrls]);

    const handlePageChange = (newPage: number) => {
        setCurrentPage(newPage);
    };

    const handleDelete = () => {
        setSelectedShortCode(null);
        fetchUrls(currentPage);
    };

    const handleSelectStats = (shortCode: string) => {
        setSelectedShortCode((prev) => prev === shortCode ? null : shortCode);
    };

    return (
        <div>
            <div style={{ marginBottom: '40px' }}>
                <h1 style={{
                    fontSize: '32px',
                    fontWeight: 700,
                    color: t.text,
                    marginBottom: '8px',
                    letterSpacing: '-0.04em',
                }}>
                    대시보드
                </h1>
                <p style={{
                    color: t.textTertiary,
                    fontSize: '15px',
                    letterSpacing: '-0.01em',
                }}>
                    생성한 URL 목록과 클릭 통계를 확인하세요.
                </p>
            </div>

            {error && (
                <div style={{ marginBottom: '24px' }}>
                    <ErrorMessage message={error} />
                </div>
            )}

            {loading && !page && (
                <p style={{ color: t.textTertiary, fontSize: '13px' }}>로딩 중...</p>
            )}

            {page && (
                <div style={{
                    backgroundColor: t.bgCard,
                    borderRadius: '12px',
                    border: `1px solid ${t.border}`,
                    padding: '24px',
                    marginBottom: '24px',
                    transition: 'all 0.3s ease',
                }}>
                    <UrlList
                        page={page}
                        onPageChange={handlePageChange}
                        onDelete={handleDelete}
                        onSelectStats={handleSelectStats}
                        selectedShortCode={selectedShortCode}
                    />
                </div>
            )}

            {selectedShortCode && (
                <StatsChart shortCode={selectedShortCode} />
            )}
        </div>
    );
}

export default DashboardPage;
