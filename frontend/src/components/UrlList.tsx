import { useState } from 'react';
import type { UrlResponse, PageResponse } from '../types/url';
import { deleteUrl } from '../api/urlApi';
import ErrorMessage from './ErrorMessage';
import { useTheme } from '../theme';

interface UrlListProps {
    page: PageResponse<UrlResponse>;
    onPageChange: (page: number) => void;
    onDelete: () => void;
    onSelectStats: (shortCode: string) => void;
    selectedShortCode: string | null;
}

function UrlList({ page, onPageChange, onDelete, onSelectStats, selectedShortCode }: UrlListProps) {
    const { t } = useTheme();
    const [deletingCode, setDeletingCode] = useState<string | null>(null);
    const [error, setError] = useState<string | null>(null);

    const handleDelete = async (shortCode: string) => {
        if (!confirm('이 URL을 비활성화하시겠습니까?')) return;
        setDeletingCode(shortCode);
        setError(null);
        try {
            const res = await deleteUrl(shortCode);
            if (!res.success) {
                setError(res.message ?? '삭제에 실패했습니다.');
                return;
            }
            onDelete();
        } catch {
            setError('서버 오류가 발생했습니다.');
        } finally {
            setDeletingCode(null);
        }
    };

    const formatDate = (iso: string) => {
        return new Date(iso).toLocaleDateString('ko-KR', {
            year: 'numeric',
            month: '2-digit',
            day: '2-digit',
        });
    };

    if (page.content.length === 0) {
        return (
            <div style={{ textAlign: 'center', padding: '48px 0', color: t.textTertiary }}>
                <p style={{ fontSize: '15px', marginBottom: '6px', color: t.textSecondary }}>생성된 URL이 없습니다.</p>
                <p style={{ fontSize: '13px' }}>홈에서 URL을 단축해보세요.</p>
            </div>
        );
    }

    const thStyle: React.CSSProperties = {
        padding: '10px 12px',
        fontWeight: 500,
        color: t.textTertiary,
        fontSize: '12px',
        textTransform: 'uppercase',
        letterSpacing: '0.04em',
    };

    const tdStyle: React.CSSProperties = {
        padding: '12px 12px',
        color: t.textSecondary,
    };

    const paginationBtnStyle = (disabled: boolean): React.CSSProperties => ({
        padding: '6px 14px',
        fontSize: '13px',
        border: `1px solid ${t.paginationBorder}`,
        borderRadius: '6px',
        backgroundColor: disabled ? 'transparent' : t.paginationBg,
        color: disabled ? t.textTertiary : t.textSecondary,
        cursor: disabled ? 'not-allowed' : 'pointer',
        transition: 'all 0.15s ease',
        letterSpacing: '-0.01em',
    });

    return (
        <div>
            {error && (
                <div style={{ marginBottom: '16px' }}>
                    <ErrorMessage message={error} />
                </div>
            )}
            <div style={{ overflowX: 'auto' }}>
                <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '13px' }}>
                    <thead>
                        <tr style={{ borderBottom: `1px solid ${t.tableBorder}`, textAlign: 'left' }}>
                            <th style={thStyle}>코드</th>
                            <th style={thStyle}>원본 URL</th>
                            <th style={{ ...thStyle, textAlign: 'right' }}>클릭</th>
                            <th style={thStyle}>만료일</th>
                            <th style={{ ...thStyle, textAlign: 'center', width: '60px' }}></th>
                        </tr>
                    </thead>
                    <tbody>
                        {page.content.map((url) => (
                            <tr
                                key={url.shortCode}
                                style={{
                                    borderBottom: `1px solid ${t.borderSubtle}`,
                                    backgroundColor: selectedShortCode === url.shortCode
                                        ? t.tableRowSelected : 'transparent',
                                    transition: 'background-color 0.15s ease',
                                }}
                            >
                                <td style={tdStyle}>
                                    <button
                                        onClick={() => onSelectStats(url.shortCode)}
                                        style={{
                                            background: 'none',
                                            border: 'none',
                                            color: t.accentText,
                                            cursor: 'pointer',
                                            fontFamily: t.mono,
                                            fontSize: '13px',
                                            padding: 0,
                                            textDecoration: 'none',
                                            transition: 'color 0.15s ease',
                                            letterSpacing: '-0.02em',
                                        }}
                                    >
                                        {url.shortCode}
                                    </button>
                                </td>
                                <td style={{
                                    ...tdStyle,
                                    maxWidth: '320px',
                                    overflow: 'hidden',
                                    textOverflow: 'ellipsis',
                                    whiteSpace: 'nowrap',
                                }}>
                                    <a href={url.originalUrl} target="_blank" rel="noopener noreferrer"
                                        style={{ color: t.textSecondary, textDecoration: 'none', transition: 'color 0.15s ease' }}>
                                        {url.originalUrl}
                                    </a>
                                </td>
                                <td style={{
                                    ...tdStyle,
                                    textAlign: 'right',
                                    fontVariantNumeric: 'tabular-nums',
                                    fontFamily: t.mono,
                                    color: t.text,
                                }}>
                                    {url.clickCount.toLocaleString()}
                                </td>
                                <td style={{ ...tdStyle, color: t.textTertiary }}>
                                    {formatDate(url.expiresAt)}
                                </td>
                                <td style={{ ...tdStyle, textAlign: 'center' }}>
                                    <button
                                        onClick={() => handleDelete(url.shortCode)}
                                        disabled={deletingCode === url.shortCode}
                                        style={{
                                            padding: '4px 10px',
                                            fontSize: '12px',
                                            border: `1px solid ${t.deleteBorder}`,
                                            borderRadius: '6px',
                                            backgroundColor: t.deleteBg,
                                            color: t.deleteText,
                                            cursor: deletingCode === url.shortCode ? 'not-allowed' : 'pointer',
                                            opacity: deletingCode === url.shortCode ? 0.4 : 1,
                                            transition: 'all 0.15s ease',
                                            letterSpacing: '-0.01em',
                                        }}
                                    >
                                        {deletingCode === url.shortCode ? '...' : '삭제'}
                                    </button>
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>

            {page.totalPages > 1 && (
                <div style={{
                    display: 'flex',
                    justifyContent: 'center',
                    alignItems: 'center',
                    gap: '12px',
                    marginTop: '20px',
                    paddingTop: '16px',
                    borderTop: `1px solid ${t.borderSubtle}`,
                }}>
                    <button
                        onClick={() => onPageChange(page.page - 1)}
                        disabled={page.page === 0}
                        style={paginationBtnStyle(page.page === 0)}
                    >
                        이전
                    </button>
                    <span style={{
                        fontSize: '12px',
                        color: t.textTertiary,
                        fontFamily: t.mono,
                    }}>
                        {page.page + 1} / {page.totalPages}
                    </span>
                    <button
                        onClick={() => onPageChange(page.page + 1)}
                        disabled={page.page >= page.totalPages - 1}
                        style={paginationBtnStyle(page.page >= page.totalPages - 1)}
                    >
                        다음
                    </button>
                </div>
            )}
        </div>
    );
}

export default UrlList;
