import { createContext, useContext, useState, useEffect } from 'react';

export interface ThemeTokens {
    bg: string;
    bgCard: string;
    bgHover: string;
    text: string;
    textSecondary: string;
    textTertiary: string;
    border: string;
    borderSubtle: string;
    accent: string;
    accentGradient: string;
    accentGlow: string;
    accentText: string;
    accentBg: string;
    accentBorder: string;
    error: string;
    errorBg: string;
    errorBorder: string;
    warning: string;
    warningBg: string;
    warningBorder: string;
    info: string;
    infoBg: string;
    infoBorder: string;
    success: string;
    successBg: string;
    successBorder: string;
    mono: string;
    inputBg: string;
    inputBorder: string;
    inputFocusBorder: string;
    inputFocusRing: string;
    headerBg: string;
    headerBorder: string;
    tableBorder: string;
    tableRowHover: string;
    tableRowSelected: string;
    deleteBg: string;
    deleteBorder: string;
    deleteText: string;
    paginationBg: string;
    paginationBorder: string;
    chartBarZero: string;
}

const dark: ThemeTokens = {
    bg: '#0a0a0a',
    bgCard: '#111',
    bgHover: 'rgba(255,255,255,0.04)',
    text: '#ededed',
    textSecondary: '#999',
    textTertiary: '#555',
    border: 'rgba(255,255,255,0.06)',
    borderSubtle: 'rgba(255,255,255,0.04)',
    accent: '#60a5fa',
    accentGradient: 'linear-gradient(135deg, #3b82f6, #7c3aed)',
    accentGlow: '0 0 20px rgba(99,102,241,0.2)',
    accentText: '#60a5fa',
    accentBg: 'rgba(99,102,241,0.06)',
    accentBorder: 'rgba(99,102,241,0.2)',
    error: '#f87171',
    errorBg: 'rgba(239,68,68,0.08)',
    errorBorder: 'rgba(239,68,68,0.2)',
    warning: '#fbbf24',
    warningBg: 'rgba(251,191,36,0.08)',
    warningBorder: 'rgba(251,191,36,0.2)',
    info: '#60a5fa',
    infoBg: 'rgba(96,165,250,0.08)',
    infoBorder: 'rgba(96,165,250,0.2)',
    success: '#4ade80',
    successBg: 'rgba(74,222,128,0.1)',
    successBorder: 'rgba(74,222,128,0.3)',
    mono: 'SFMono-Regular, Menlo, Monaco, Consolas, monospace',
    inputBg: '#0a0a0a',
    inputBorder: 'rgba(255,255,255,0.1)',
    inputFocusBorder: 'rgba(99,102,241,0.6)',
    inputFocusRing: '0 0 0 3px rgba(99,102,241,0.15)',
    headerBg: 'rgba(10,10,10,0.8)',
    headerBorder: 'rgba(255,255,255,0.08)',
    tableBorder: 'rgba(255,255,255,0.06)',
    tableRowHover: 'rgba(255,255,255,0.02)',
    tableRowSelected: 'rgba(99,102,241,0.06)',
    deleteBg: 'rgba(239,68,68,0.06)',
    deleteBorder: 'rgba(239,68,68,0.2)',
    deleteText: '#f87171',
    paginationBg: 'rgba(255,255,255,0.04)',
    paginationBorder: 'rgba(255,255,255,0.08)',
    chartBarZero: 'rgba(255,255,255,0.04)',
};

const light: ThemeTokens = {
    bg: '#fafafa',
    bgCard: '#ffffff',
    bgHover: 'rgba(0,0,0,0.02)',
    text: '#111',
    textSecondary: '#666',
    textTertiary: '#999',
    border: 'rgba(0,0,0,0.08)',
    borderSubtle: 'rgba(0,0,0,0.04)',
    accent: '#2563eb',
    accentGradient: 'linear-gradient(135deg, #2563eb, #7c3aed)',
    accentGlow: '0 0 20px rgba(37,99,235,0.15)',
    accentText: '#2563eb',
    accentBg: 'rgba(37,99,235,0.05)',
    accentBorder: 'rgba(37,99,235,0.2)',
    error: '#dc2626',
    errorBg: 'rgba(220,38,38,0.06)',
    errorBorder: 'rgba(220,38,38,0.15)',
    warning: '#d97706',
    warningBg: 'rgba(217,119,6,0.06)',
    warningBorder: 'rgba(217,119,6,0.15)',
    info: '#2563eb',
    infoBg: 'rgba(37,99,235,0.06)',
    infoBorder: 'rgba(37,99,235,0.15)',
    success: '#16a34a',
    successBg: 'rgba(22,163,74,0.06)',
    successBorder: 'rgba(22,163,74,0.15)',
    mono: 'SFMono-Regular, Menlo, Monaco, Consolas, monospace',
    inputBg: '#fff',
    inputBorder: 'rgba(0,0,0,0.12)',
    inputFocusBorder: 'rgba(37,99,235,0.5)',
    inputFocusRing: '0 0 0 3px rgba(37,99,235,0.1)',
    headerBg: 'rgba(250,250,250,0.85)',
    headerBorder: 'rgba(0,0,0,0.06)',
    tableBorder: 'rgba(0,0,0,0.06)',
    tableRowHover: 'rgba(0,0,0,0.015)',
    tableRowSelected: 'rgba(37,99,235,0.04)',
    deleteBg: 'rgba(220,38,38,0.05)',
    deleteBorder: 'rgba(220,38,38,0.15)',
    deleteText: '#dc2626',
    paginationBg: 'rgba(0,0,0,0.03)',
    paginationBorder: 'rgba(0,0,0,0.08)',
    chartBarZero: 'rgba(0,0,0,0.04)',
};

type ThemeMode = 'dark' | 'light';

interface ThemeContextValue {
    mode: ThemeMode;
    t: ThemeTokens;
    toggle: () => void;
}

const ThemeContext = createContext<ThemeContextValue>({
    mode: 'dark',
    t: dark,
    toggle: () => {},
});

export function useTheme() {
    return useContext(ThemeContext);
}

export function ThemeProvider({ children }: { children: React.ReactNode }) {
    const [mode, setMode] = useState<ThemeMode>(() => {
        const saved = localStorage.getItem('shortly-theme');
        return (saved === 'light' || saved === 'dark') ? saved : 'dark';
    });

    useEffect(() => {
        localStorage.setItem('shortly-theme', mode);
    }, [mode]);

    const toggle = () => setMode((prev) => prev === 'dark' ? 'light' : 'dark');

    return (
        <ThemeContext.Provider value={{ mode, t: mode === 'dark' ? dark : light, toggle }}>
            {children}
        </ThemeContext.Provider>
    );
}
