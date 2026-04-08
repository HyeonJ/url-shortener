import { Link, Outlet, useLocation } from 'react-router-dom';
import { useTheme } from '../theme';

function Layout() {
    const location = useLocation();
    const { mode, t, toggle } = useTheme();

    const isActive = (path: string) => location.pathname === path;

    const navLink = (path: string, label: string) => (
        <Link
            to={path}
            style={{
                color: isActive(path) ? t.text : t.textSecondary,
                textDecoration: 'none',
                fontSize: '14px',
                fontWeight: isActive(path) ? 500 : 400,
                padding: '6px 12px',
                borderRadius: '6px',
                backgroundColor: isActive(path) ? t.bgHover : 'transparent',
                transition: 'all 0.2s ease',
                letterSpacing: '-0.01em',
            }}
        >
            {label}
        </Link>
    );

    return (
        <div style={{
            minHeight: '100vh',
            backgroundColor: t.bg,
            fontFamily: '-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif',
            color: t.text,
            transition: 'background-color 0.3s ease, color 0.3s ease',
        }}>
            <header style={{
                borderBottom: `1px solid ${t.headerBorder}`,
                backdropFilter: 'blur(12px)',
                WebkitBackdropFilter: 'blur(12px)',
                backgroundColor: t.headerBg,
                position: 'sticky',
                top: 0,
                zIndex: 50,
                transition: 'background-color 0.3s ease, border-color 0.3s ease',
            }}>
                <div style={{
                    maxWidth: '1000px',
                    margin: '0 auto',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    height: '56px',
                    padding: '0 24px',
                }}>
                    <Link to="/" style={{
                        textDecoration: 'none',
                        color: t.text,
                        fontWeight: 700,
                        fontSize: '17px',
                        letterSpacing: '-0.03em',
                        display: 'flex',
                        alignItems: 'center',
                        gap: '8px',
                    }}>
                        <span style={{
                            display: 'inline-flex',
                            alignItems: 'center',
                            justifyContent: 'center',
                            width: '24px',
                            height: '24px',
                            borderRadius: '6px',
                            background: t.accentGradient,
                            fontSize: '13px',
                            fontWeight: 800,
                            color: '#fff',
                        }}>S</span>
                        Shortly
                    </Link>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '4px' }}>
                        <nav style={{ display: 'flex', gap: '4px' }}>
                            {navLink('/', 'URL 단축')}
                            {navLink('/dashboard', '대시보드')}
                        </nav>
                        <button
                            onClick={toggle}
                            style={{
                                marginLeft: '12px',
                                padding: '6px 10px',
                                fontSize: '14px',
                                border: `1px solid ${t.border}`,
                                borderRadius: '6px',
                                backgroundColor: 'transparent',
                                color: t.textSecondary,
                                cursor: 'pointer',
                                transition: 'all 0.2s ease',
                                lineHeight: 1,
                            }}
                            title={mode === 'dark' ? '라이트 모드' : '다크 모드'}
                        >
                            {mode === 'dark' ? '☀' : '☾'}
                        </button>
                    </div>
                </div>
            </header>
            <main style={{
                maxWidth: '1000px',
                margin: '0 auto',
                padding: '48px 24px',
            }}>
                <Outlet />
            </main>
        </div>
    );
}

export default Layout;
