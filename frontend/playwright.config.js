import { defineConfig } from '@playwright/test';

// End-to-end tests. The backend must already be running on :8080 with the "demo"
// profile and an empty database. See README.md.
export default defineConfig({
  testDir: './e2e',
  workers: 1,
  use: {
    baseURL: 'http://localhost:4173',
    // Set PLAYWRIGHT_CHANNEL=chrome to use an installed Chrome.
    channel: process.env.PLAYWRIGHT_CHANNEL,
    trace: 'retain-on-failure',
  },
  webServer: {
    command: 'npm run build && npm run preview -- --strictPort',
    url: 'http://localhost:4173',
    reuseExistingServer: false,
  },
});
