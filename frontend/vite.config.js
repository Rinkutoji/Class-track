import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

// The browser only talks to this server, which forwards /api to Spring Boot.
// Same origin means no CORS setup and the refresh cookie works as in production.
const proxy = {
  '/api': {
    target: process.env.API_PROXY_TARGET || 'http://localhost:8080',
    changeOrigin: false,
    xfwd: true, // passes the client's address on, for FORWARD_HEADERS_STRATEGY=native
  },
};

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: { port: 5173, proxy },
  preview: { port: 4173, proxy },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.js'],
    include: ['src/**/*.test.{js,jsx}'],
  },
});
