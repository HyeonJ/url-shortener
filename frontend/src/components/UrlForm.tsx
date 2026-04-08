import { useState } from 'react';
import type { UrlCreateRequest } from '../types/url';
import { useTheme } from '../theme';

interface UrlFormProps {
    onSubmit: (data: UrlCreateRequest) => Promise<void>;
    loading: boolean;
    errorCode: string | null;
}

function UrlForm({ onSubmit, loading, errorCode }: UrlFormProps) {
    const { t } = useTheme();
    const [originalUrl, setOriginalUrl] = useState('');
    const [expiresInDays, setExpiresInDays] = useState(90);
    const [focused, setFocused] = useState(false);

    const isInvalidUrl = errorCode === 'INVALID_URL' || errorCode === 'URL_TOO_LONG';
    const isDisabled = loading || !originalUrl.trim();

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!originalUrl.trim() || loading) return;
        await onSubmit({ originalUrl: originalUrl.trim(), expiresInDays });
    };

    const getBorderColor = () => {
        if (isInvalidUrl) return t.errorBorder;
        if (focused) return t.inputFocusBorder;
        return t.inputBorder;
    };

    return (
        <form onSubmit={handleSubmit}>
            <div style={{ marginBottom: '16px' }}>
                <input
                    type="text"
                    value={originalUrl}
                    onChange={(e) => setOriginalUrl(e.target.value)}
                    onFocus={() => setFocused(true)}
                    onBlur={() => setFocused(false)}
                    placeholder="https://example.com/very/long/url"
                    style={{
                        width: '100%',
                        padding: '14px 18px',
                        fontSize: '15px',
                        fontFamily: t.mono,
                        letterSpacing: '-0.01em',
                        border: `1px solid ${getBorderColor()}`,
                        borderRadius: '10px',
                        outline: 'none',
                        boxSizing: 'border-box',
                        transition: 'all 0.2s ease',
                        backgroundColor: t.inputBg,
                        color: t.text,
                        boxShadow: focused ? t.inputFocusRing : 'none',
                    }}
                />
            </div>
            <div style={{ display: 'flex', gap: '12px', alignItems: 'center' }}>
                <span style={{ fontSize: '13px', color: t.textTertiary, whiteSpace: 'nowrap' }}>
                    만료
                </span>
                <select
                    value={expiresInDays}
                    onChange={(e) => setExpiresInDays(Number(e.target.value))}
                    style={{
                        padding: '8px 12px',
                        fontSize: '13px',
                        border: `1px solid ${t.inputBorder}`,
                        borderRadius: '8px',
                        backgroundColor: t.inputBg,
                        color: t.textSecondary,
                        outline: 'none',
                        cursor: 'pointer',
                        transition: 'all 0.2s ease',
                    }}
                >
                    <option value={7}>7일</option>
                    <option value={30}>30일</option>
                    <option value={90}>90일</option>
                    <option value={180}>180일</option>
                    <option value={365}>365일</option>
                </select>
                <button
                    type="submit"
                    disabled={isDisabled}
                    style={{
                        marginLeft: 'auto',
                        padding: '10px 28px',
                        fontSize: '14px',
                        fontWeight: 600,
                        color: isDisabled ? t.textTertiary : '#fff',
                        background: isDisabled ? t.bgHover : t.accentGradient,
                        border: `1px solid ${isDisabled ? t.border : t.accentBorder}`,
                        borderRadius: '10px',
                        cursor: isDisabled ? 'not-allowed' : 'pointer',
                        transition: 'all 0.2s ease',
                        letterSpacing: '-0.01em',
                        boxShadow: isDisabled ? 'none' : t.accentGlow,
                    }}
                >
                    {loading ? '생성 중...' : 'URL 단축'}
                </button>
            </div>
        </form>
    );
}

export default UrlForm;
