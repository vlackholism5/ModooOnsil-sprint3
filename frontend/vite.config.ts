import { readFileSync } from "node:fs";
import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

const fontCss = readFileSync(
  new URL("./src/assets/krds-font-fallback.css", import.meta.url),
  "utf8",
);
const remoteFontImport =
  '@import"https://cdn.jsdelivr.net/gh/orioncactus/pretendard@v1.3.9/dist/web/static/pretendard-gov.min.css";';

export default defineConfig({
  plugins: [
    {
      name: "inline-krds-font-definitions",
      enforce: "pre",
      transform(code, id) {
        const path = id.split("?")[0].replaceAll("\\", "/");
        if (!path.endsWith("/krds-react/dist/index.css")) return null;
        if (!code.includes(remoteFontImport)) {
          this.warn("KRDS font import changed; verify the font-loading configuration.");
          return null;
        }
        return { code: code.replace(remoteFontImport, fontCss), map: null };
      },
    },
    react(),
  ],
  server: {
    port: 5173,
    strictPort: true,
    proxy: { "/api": "http://localhost:18881" },
  },
});
