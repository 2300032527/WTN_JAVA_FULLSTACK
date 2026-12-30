import { defineConfig } from "@playwright/test";
export default defineConfig({
  testDir: "./tests",
  outputDir: "../runtime/ui-tests",
  reporter: "list",
  use: { channel: "chrome", headless: true },
  expect: { timeout: 15000 },
});
