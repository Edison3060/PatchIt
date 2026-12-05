import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import { proxyTargetPath } from './src/api/proxy-path.ts';

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: false,
        rewrite: proxyTargetPath
      }
    }
  }
});
