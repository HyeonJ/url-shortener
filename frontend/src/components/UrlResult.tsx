import { useState } from 'react';
import type { UrlCreateResponse } from '../types/url';
import { useTheme } from '../theme';

interface UrlResultProps {
    result: UrlCreateResponse;
}

function UrlResult({ result }: UrlResultProps) {
    const { t } = useTheme();
    const [copied, setCopied] = useState(false);

    const handleCopy = async () => {
        try {
            await navigator.clipboard.writeText(result.shortUrl);
            setCopied(true);
            setTimeout(() => setCopied(false), 2000);
        } catch {
            const textarea = document.createElement('textarea');
            textarea.value = result.shortUrl;
            document.body.appendChild(textarea);
            textarea.select();
            document.execCommand('copy');
            document.body.removeChild(textarea);
            setCopied(true);
            setTimeout(() => setCopied(false), 2000);
        }
    };

    const formatDate = (iso: string) => {
        return new Date(iso).toLocaleDateString('ko-KR', {
            year: 'numeric',
            month: 'long',
            day: 'numeric',
        });
    };

    return (
        <div style={{
            background: t.accentBg,
            border: `1px solid ${t.accentBorder}`,
            borderRadius: '12px',
            padding: '24px',
            transition: 'all 0.3s ease',
        }}>
            <p style={{
                fontSize: '12px',
                color: t.textTertiary,
                margin: '0 0 10px',
                textTransform: 'uppercase',
                letterSpacing: '0.06em',
                fontWeight: 500,
            }}>단축 URL</p>
            <div style={{ display: 'flex', alignItems: 'center', gap: '12px', marginBottom: '16px' }}>
                <a
                    href={result.shortUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    style={{
                        fontSize: '20px',
                        fontWeight: 600,
                        fontFamily: t.mono,
                        background: t.accentGradient,
                        WebkitBackgroundClip: 'text',
                        WebkitTextFillColor: 'transparent',
                        textDecoration: 'none',
                        wordBreak: 'break-all',
                        letterSpacing: '-0.02em',
                    }}
                >
                    {result.shortUrl}
                </a>
                <button
                    onClick={handleCopy}
                    style={{
                        flexShrink: 0,
                        padding: '6px 14px',
                        fontSize: '12px',
                        fontWeight: 500,
                        border: `1px solid ${copied ? t.successBorder : t.border}`,
                        borderRadius: '6px',
                        backgroundColor: copied ? t.successBg : t.bgHover,
                        color: copied ? t.success : t.textSecondary,
                        cursor: 'pointer',
                        transition: 'all 0.2s ease',
                        letterSpacing: '-0.01em',
                    }}
                >
                    {copied ? '복사됨' : '복사'}
                </button>
            </div>
            <div style={{
                fontSize: '13px',
                color: t.textTertiary,
                display: 'flex',
                gap: '20px',
                letterSpacing: '-0.01em',
            }}>
                <span>원본 <span style={{ color: t.textSecondary }}>{result.originalUrl.length > 60 ? result.originalUrl.slice(0, 60) + '...' : result.originalUrl}</span></span>
                <span>만료 <span style={{ color: t.textSecondary }}>{formatDate(result.expiresAt)}</span></span>
            </div>
        </div>
    );
}

export default UrlResult;
