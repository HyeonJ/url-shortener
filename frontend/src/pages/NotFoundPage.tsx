import { Link } from 'react-router-dom';
import { useTheme } from '../theme';

function NotFoundPage() {
    const { t } = useTheme();

    return (
        <div style={{ textAlign: 'center', paddingTop: '100px' }}>
            <h1 style={{
                fontSize: '80px',
                fontWeight: 800,
                margin: 0,
                letterSpacing: '-0.06em',
                color: t.border,
                lineHeight: 1,
            }}>404</h1>
            <p style={{
                fontSize: '15px',
                color: t.textTertiary,
                marginTop: '16px',
                marginBottom: '28px',
                letterSpacing: '-0.01em',
            }}>
                페이지를 찾을 수 없습니다.
            </p>
            <Link
                to="/"
                style={{
                    color: t.accentText,
                    textDecoration: 'none',
                    fontSize: '14px',
                    fontWeight: 500,
                    padding: '8px 20px',
                    borderRadius: '8px',
                    border: `1px solid ${t.accentBorder}`,
                    backgroundColor: t.accentBg,
                    transition: 'all 0.2s ease',
                    letterSpacing: '-0.01em',
                }}
            >
                홈으로 돌아가기
            </Link>
        </div>
    );
}

export default NotFoundPage;
