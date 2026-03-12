import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
    plugins: [react()],
    server: {
        port: 5173,
        proxy: {
            // forward /api/* to Spring Boot (running on 8080)

            '/api': {
                target: 'http://localhost:8080',
                changeOrigin: true,
                // remove the `/api` prefix when forwarding so `/api/auth/login` -> `/auth/login`
                rewrite: (path) => path.replace(/^\/api/, '')
            }
        }
    }
})