import { defineConfig } from "@playwright/test";
export default defineConfig({
  use: {
    baseURL: "http://localhost:4173/Kindred-MC/",
    launchOptions: {
      args: ["--enable-unsafe-swiftshader"],
      executablePath: process.env.CHROMIUM,
    },
  },
  webServer: {
    command: "npx vite preview --base=/Kindred-MC/ --port 4173",
    url: "http://localhost:4173/Kindred-MC/",
    reuseExistingServer: !process.env.CI,
  },
});
