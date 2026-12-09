/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx,ts,tsx}'],
  theme: {
    extend: {
      colors: {
        navy: {
          950: '#091120',
          900: '#101D35',
          800: '#172746',
          700: '#24385E',
        },
        royal: {
          50: '#EFF6FF',
          100: '#DBEAFE',
          500: '#3B82F6',
          600: '#2563EB',
          700: '#1D4ED8',
        },
        tealBrand: {
          50: '#F0FDFA',
          100: '#CCFBF1',
          500: '#14B8A6',
          600: '#0D9488',
          700: '#0F766E',
        },
        surface: '#F5F7FB',
      },
      boxShadow: {
        soft: '0 1px 3px rgba(16, 29, 53, 0.05), 0 4px 12px -2px rgba(16, 29, 53, 0.04)',
        card: '0 1px 2px rgba(16, 29, 53, 0.04), 0 10px 28px -8px rgba(16, 29, 53, 0.08)',
        elevated: '0 12px 32px -8px rgba(16, 29, 53, 0.14)',
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'Segoe UI', 'Roboto', 'sans-serif'],
      },
      keyframes: {
        fadeSlideUp: {
          '0%': { opacity: '0', transform: 'translateY(8px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
      },
      animation: {
        'fade-in': 'fadeSlideUp 0.25s ease-out forwards',
      },
    },
  },
  plugins: [],
};
