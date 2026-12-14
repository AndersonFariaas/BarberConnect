import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: { port: 5173, strictPort: true },
  preview: { port: 4173, strictPort: true },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: ['./src/test/setup.js'],
    // Mesma URL usada pelos handlers do MSW, independente de um .env local
    env: { VITE_API_URL: 'http://localhost:8080/api' },
    restoreMocks: true,
    // testes de página digitam com user-event; com todos os arquivos em paralelo, 5 s é pouco
    testTimeout: 20000,
    coverage: {
      provider: 'v8',
      include: ['src/**/*.{js,jsx}'],
      exclude: ['src/main.jsx', 'src/test/**', 'src/**/*.test.{js,jsx}'],
      reporter: ['text-summary', 'html'],
    },
  },
});
