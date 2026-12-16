import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The React app lives at /app on the website.
// While developing (npm run dev), API calls and pictures are sent on to Spring Boot on port 8080.
// "npm run build" makes the finished app in dist/. Copy dist/ to src/main/resources/static/app/ to publish it.
// The app is opened at /app/index.html and uses # links (for example /app/index.html#/halls).
export default defineConfig({
  plugins: [react()],
  base: '/app/',
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
      '/uploads': 'http://localhost:8080',
    },
  },
  build: {
    outDir: 'dist',
    emptyOutDir: true,
  },
});
