import { useEffect, useState } from 'react';
import type { UrlStatsResponse } from '../types/url';
import { getStats } from '../api/urlApi';
import ErrorMessage from './ErrorMessage';
import { useTheme } from '../theme';

interface StatsChartProps {
    shortCode: string;
}

function StatsChart({ shortCode }: StatsChartProps) {
    const { mode, t } = useTheme();
    const [stats, setStats] = useState<UrlStatsResponse | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        let cancelled = false;
        setLoading(true);
        setError(null);

        getStats(shortCode, 30)
            .then((res) => {
                if (cancelled) return;
                if (!res.success) {
                    setError(res.message ?? '통계를 불러올 수 없습니다.');
                    return;
                }
                setStats(res.data);
            })
            .catch(() => {
                if (!cancelled) setError('서버 오류가 발생했습니다.');
            })
            .finally(() => {
                if (!cancelled) setLoading(false);
            });

        return () => { cancelled = true; };
    }, [shortCode]);

    if (loading) {
        return <p style={{ color: t.textTertiary, fontSize: '13px', letterSpacing: '-0.01em' }}>통계 로딩 중...</p>;
    }

    if (error) {
        return <ErrorMessage message={error} />;
    }

    if (!stats) return null;

    const maxCount = Math.max(...stats.dailyClicks.map((d) => d.count), 1);

    const getBarBg = (pct: number) => {
        if (mode === 'dark') {
            return `linear-gradient(to top, rgba(59,130,246,${0.3 + pct * 0.7}), rgba(124,58,237,${0.3 + pct * 0.7}))`;
        }
        return `linear-gradient(to top, rgba(37,99,235,${0.2 + pct * 0.6}), rgba(124,58,237,${0.2 + pct * 0.6}))`;
    };

    return (
        <div style={{
            backgroundColor: t.bgCard,
            borderRadius: '12px',
            border: `1px solid ${t.border}`,
            padding: '24px',
            transition: 'all 0.3s ease',
        }}>
            <div style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'baseline',
                marginBottom: '24px',
            }}>
                <h3 style={{
                    margin: 0,
                    fontSize: '14px',
                    fontWeight: 500,
                    color: t.textSecondary,
                    letterSpacing: '-0.01em',
                }}>
                    <span style={{ fontFamily: t.mono, color: t.accentText }}>{stats.shortCode}</span>
                    <span style={{ margin: '0 8px', color: t.textTertiary }}>/</span>
                    클릭 통계
                </h3>
                <span style={{
                    fontSize: '24px',
                    fontWeight: 700,
                    fontFamily: t.mono,
                    background: t.accentGradient,
                    WebkitBackgroundClip: 'text',
                    WebkitTextFillColor: 'transparent',
                    letterSpacing: '-0.03em',
                }}>
                    {stats.totalClicks.toLocaleString()}
                </span>
            </div>

            {stats.dailyClicks.length === 0 ? (
                <p style={{
                    textAlign: 'center',
                    color: t.textTertiary,
                    fontSize: '13px',
                    padding: '32px 0',
                    letterSpacing: '-0.01em',
                }}>
                    클릭 데이터가 없습니다.
                </p>
            ) : (
                <div style={{
                    display: 'flex',
                    alignItems: 'flex-end',
                    gap: '2px',
                    height: '140px',
                }}>
                    {stats.dailyClicks.slice().reverse().map((day) => {
                        const pct = day.count === 0 ? 0 : day.count / maxCount;
                        const height = day.count === 0 ? 2 : pct * 120;
                        return (
                            <div
                                key={day.date}
                                title={`${day.date}: ${day.count}회`}
                                style={{
                                    flex: 1,
                                    display: 'flex',
                                    flexDirection: 'column',
                                    alignItems: 'center',
                                    justifyContent: 'flex-end',
                                    height: '100%',
                                    cursor: 'default',
                                }}
                            >
                                <div
                                    style={{
                                        width: '100%',
                                        maxWidth: '20px',
                                        height: `${height}px`,
                                        background: day.count === 0 ? t.chartBarZero : getBarBg(pct),
                                        borderRadius: '3px 3px 0 0',
                                        transition: 'height 0.3s ease, background 0.3s ease',
                                    }}
                                />
                            </div>
                        );
                    })}
                </div>
            )}

            {stats.dailyClicks.length > 0 && (
                <div style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    marginTop: '10px',
                    fontSize: '11px',
                    fontFamily: t.mono,
                    color: t.textTertiary,
                }}>
                    <span>{stats.dailyClicks[stats.dailyClicks.length - 1].date}</span>
                    <span>{stats.dailyClicks[0].date}</span>
                </div>
            )}
        </div>
    );
}

export default StatsChart;
