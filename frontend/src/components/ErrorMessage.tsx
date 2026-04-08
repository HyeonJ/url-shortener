import { useTheme } from '../theme';

interface ErrorMessageProps {
    message: string;
    type?: 'error' | 'warning' | 'info';
}

function ErrorMessage({ message, type = 'error' }: ErrorMessageProps) {
    const { t } = useTheme();

    const styles = {
        error: { color: t.error, bg: t.errorBg, border: t.errorBorder, icon: '✕' },
        warning: { color: t.warning, bg: t.warningBg, border: t.warningBorder, icon: '!' },
        info: { color: t.info, bg: t.infoBg, border: t.infoBorder, icon: 'i' },
    } as const;

    const s = styles[type];

    return (
        <div style={{
            padding: '12px 16px',
            borderRadius: '8px',
            border: `1px solid ${s.border}`,
            backgroundColor: s.bg,
            color: s.color,
            fontSize: '14px',
            display: 'flex',
            alignItems: 'center',
            gap: '10px',
            letterSpacing: '-0.01em',
            transition: 'all 0.3s ease',
        }}>
            <span style={{
                display: 'inline-flex',
                alignItems: 'center',
                justifyContent: 'center',
                width: '20px',
                height: '20px',
                borderRadius: '50%',
                backgroundColor: s.border,
                fontSize: '11px',
                fontWeight: 700,
                flexShrink: 0,
            }}>{s.icon}</span>
            {message}
        </div>
    );
}

export default ErrorMessage;
