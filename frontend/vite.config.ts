import { defineConfig } from 'vite'

export default defineConfig({
  server: {
    proxy: {
      '/spring': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/spring(?=\/|$)/, ''),
      },
    },
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (id.includes('three.core.js')) return 'three-core'
          if (id.includes('three.module.js')) return 'three-webgl'
        },
      },
    },
  },
})
