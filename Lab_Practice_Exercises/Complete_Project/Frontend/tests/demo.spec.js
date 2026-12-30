import { test, expect } from "@playwright/test";
test.use({ baseURL: "http://127.0.0.1:8180", viewport: { width: 1440, height: 960 } });
test.setTimeout(150000);
test("academic screens and forms", async ({ page }) => {
  const shot = async (name) =>
    page.screenshot({ path: "../documentation/screenshots/" + name + ".png", fullPage: true });
  await page.goto("/");
  await expect(page.getByText("Welcome back")).toBeVisible();
  await shot("login");
  await page.getByText("Create an account").click();
  await page.getByRole("button", { name: "Create account" }).click();
  await expect(page.locator("input:invalid").first()).toBeVisible();
  await page.getByRole("link", { name: "Sign in" }).click();
  for (const role of ["Admin", "Faculty", "Student"]) {
    await page.getByRole("button", { name: role, exact: true }).click();
    await page.getByRole("button", { name: "Sign in" }).click();
    await expect(page.getByText("Data Structures").first()).toBeVisible({ timeout: 30000 });
    await expect(page.getByRole("alert")).toHaveCount(0);
    await shot(role.toLowerCase());
    if (role === "Admin") {
      await page.getByRole("button", { name: "Add student" }).click();
      await expect(page.getByRole("dialog")).toBeVisible();
      await page.getByText("Cancel").click();
      await page.getByRole("link", { name: "Students", exact: true }).first().click();
      await page.getByPlaceholder("Search records").fill("Nisha");
      await expect(page.getByText("Nisha Patel").first()).toBeVisible();
    }
    if (role === "Faculty") {
      await page.locator("nav").getByText("Marks").click();
      await page.getByTitle("Edit", { exact: true }).first().click();
      await page.locator("input[name=score]").fill("101");
      await page.getByText("Save").click();
      await expect(page.locator("input:invalid")).toBeVisible();
      await page.getByText("Cancel").click();
    }
    if (role === "Student") {
      await page.locator("nav").getByText("Reports").click();
      await expect(page.getByText("94/100")).toBeVisible();
      await shot("report");
      await page.setViewportSize({ width: 390, height: 844 });
      await page.getByRole("button", { name: "Menu" }).click();
      await page.locator("nav").getByText("Overview").click();
      await expect(page.getByText("My courses")).toBeVisible();
      await shot("mobile");
      await page.getByRole("button", { name: "Menu" }).click();
    }
    await page.getByText("Sign out").click();
    await expect(page.getByText("Welcome back")).toBeVisible();
  }
});
