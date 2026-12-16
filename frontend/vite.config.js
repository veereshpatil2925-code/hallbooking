import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The React app lives at /app on the website.
// While developing (npm run dev), API calls and pictures are sent on to Spring Boot on port 8080.
// "npm run build" puts the finished app inside Spring Boot's static folder.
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
