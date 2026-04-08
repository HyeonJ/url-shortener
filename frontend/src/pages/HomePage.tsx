import { useState } from 'react';
import type { UrlCreateRequest, UrlCreateResponse } from '../types/url';
import { createUrl } from '../api/urlApi';
import UrlForm from '../components/UrlForm';
import UrlResult from '../components/UrlResult';
import ErrorMessage from '../components/ErrorMessage';
import { useTheme } from '../theme';

function HomePage() {
    const { t } = useTheme();
    const [result, setResult] = useState<UrlCreateResponse | null>(null);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [errorCode, setErrorCode] = useState<string | null>(null);

    const handleSubmit = async (data: UrlCreateRequest) => {
        setLoading(true);
        setError(null);
        setErrorCode(null);
        setResult(null);

        try {
            const res = await createUrl(data);
            if (!res.success) {
                setErrorCode(res.errorCode);
                if (res.errorCode === 'RATE_LIMIT_EXCEEDED') {
                    setError('요청이 너무 많습니다. 1분 후 다시 시도해주세요.');
                } else {
                    setError(res.message ?? 'URL 생성에 실패했습니다.');
                }
                return;
            }
            setResult(res.data);
        } catch {
            setError('서버 오류가 발생했습니다.');
        } finally {
            setLoading(false);
        }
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
                    URL 단축
                </h1>
                <p style={{
                    color: t.textTertiary,
                    fontSize: '15px',
                    letterSpacing: '-0.01em',
                }}>
                    긴 URL을 짧은 링크로 변환하세요.
                </p>
            </div>

            <div style={{
                backgroundColor: t.bgCard,
                borderRadius: '12px',
                border: `1px solid ${t.border}`,
                padding: '24px',
                marginBottom: '24px',
                transition: 'all 0.3s ease',
            }}>
                <UrlForm onSubmit={handleSubmit} loading={loading} errorCode={errorCode} />
            </div>

            {error && (
                <div style={{ marginBottom: '24px' }}>
                    <ErrorMessage
                        message={error}
                        type={errorCode === 'RATE_LIMIT_EXCEEDED' ? 'warning' : 'error'}
                    />
                </div>
            )}

            {result && <UrlResult result={result} />}
        </div>
    );
}

export default HomePage;
