import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";

export default defineConfig({
  plugins: [react()],
  // Spring Boot serves everything in this folder
  build: { outDir: "../target/classes/static", emptyOutDir: true },
  // For "npm run dev": the page comes from Vite and the data from the running app
  server: { proxy: { "/graphql": "http://localhost:8080", "/api": "http://localhost:8080" } },
});
