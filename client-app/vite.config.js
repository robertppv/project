import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// Dev server proxy lets `npm run dev` talk to the backends without CORS fuss.
// In production the app talks directly to the services using window.APP_CONFIG.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
  },
});
