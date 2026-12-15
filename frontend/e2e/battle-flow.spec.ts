import { expect, test } from "@playwright/test";

test.describe("PokéSim Arena E2E Flows", () => {
  test("Landing Quick Play -> Turn 1 -> Full Logs -> Forfeit -> Match History", async ({ page }) => {
    await page.goto("/");
    await expect(page.getByRole("heading", { name: "PokéSim Arena" })).toBeVisible();

    const quickPlayBtn = page.getByRole("button", { name: "Quick Play" });
    await expect(quickPlayBtn).toBeEnabled({ timeout: 15_000 });
    await quickPlayBtn.click();

    await page.waitForURL(/\/battle\/[a-z0-9-]+/i);
    const battleUrl = page.url();
    const battleId = battleUrl.split("/battle/")[1];
    expect(battleId).toBeTruthy();

    await expect(page.getByText(`Battle #${battleId}`)).toBeVisible();

    // Verify BattleMessageBox sits directly below MoveGrid in the right column on desktop
    // and that the entire battle page fits inside one 1280x800 viewport without scrolling
    const layoutCheck = await page.evaluate(() => {
      const moveHeading = Array.from(document.querySelectorAll("h2")).find((h) =>
        /Choose Move/i.test(h.textContent ?? "")
      );
      const movePanel = moveHeading?.closest(".rounded-2xl");
      const logPanel = document.querySelector('section[aria-label="Battle message box"]');
      if (!movePanel || !logPanel) return null;
      const m = movePanel.getBoundingClientRect();
      const l = logPanel.getBoundingClientRect();
      return {
        moveBottom: m.bottom,
        logTop: l.top,
        xDiff: Math.abs(m.left - l.left),
        scrollHeight: document.documentElement.scrollHeight,
        innerHeight: window.innerHeight,
      };
    });
    expect(layoutCheck).not.toBeNull();
    expect(layoutCheck!.logTop).toBeGreaterThanOrEqual(layoutCheck!.moveBottom);
    expect(layoutCheck!.xDiff).toBeLessThan(20);
    expect(layoutCheck!.scrollHeight).toBeLessThanOrEqual(layoutCheck!.innerHeight + 2);

    // Execute Turn 1 via the first available move button
    const moveButtons = page.locator("button").filter({ hasText: /PP \d+\/\d+/ });
    await expect(moveButtons.first()).toBeVisible();
    await moveButtons.first().click();

    await expect(page.getByText("Turn 1", { exact: true })).toBeVisible();

    // Open and close Full Battle Log modal
    await page.getByRole("button", { name: /Full Logs/i }).click();
    await expect(page.getByRole("heading", { name: /Full Battle Log/i })).toBeVisible();
    await page.getByRole("button", { name: /Close/i }).first().click();

    // Forfeit battle and verify it persists in /history
    await page.getByRole("button", { name: "Forfeit" }).click();
    await page.getByRole("button", { name: "Confirm Forfeit" }).click();

    await expect(page.getByRole("heading", { name: "Defeat!" })).toBeVisible({ timeout: 10_000 });
    await page.getByRole("link", { name: /Match History/i }).click();

    await page.waitForURL(/\/history/);
    await expect(page.getByText(`#${battleId}`)).toBeVisible();
  });

  test("Team Builder Gen 9 filter, Competitive Editor, Saved Team Preset & 2v2 Doubles launch", async ({ page }) => {
    await page.goto("/select");
    await expect(page.getByRole("heading", { name: "Build Your 6-Pokémon Team" })).toBeVisible();

    // Filter to Gen 9 and verify count changes to 120
    await page.getByRole("button", { name: "Gen 9", exact: true }).click();
    await expect(page.getByText(/Showing\s+120\s+of\s+1025 Pokémon/i)).toBeVisible();

    // Auto-fill 6-Pokemon party
    await page.getByRole("button", { name: /Auto-Fill Rest/i }).click();
    await expect(page.getByText(/Your 6-Pokémon Party \(6\/6\)/)).toBeVisible();

    // Verify Ability dropdown restricts Slot #1 (Charmander) to its own species abilities
    await page.getByRole("button", { name: /LEAD 1/i }).click();
    const abilityOptions = await page.locator('select[aria-label="Ability"] option').allTextContents();
    expect(abilityOptions.length).toBeGreaterThan(0);
    expect(abilityOptions.length).toBeLessThanOrEqual(3);
    expect(abilityOptions.some((opt) => /Blaze/i.test(opt))).toBe(true);
    expect(abilityOptions.some((opt) => /Drizzle/i.test(opt))).toBe(false);

    // Apply Physical Sweeper preset on focused slot
    await page.getByRole("button", { name: "Physical Sweeper" }).click();
    await expect(page.getByText(/Used:\s*508\s*\/ 510/i)).toBeVisible();

    // Save squad preset and clean it up
    const presetName = `E2E Squad ${Date.now().toString().slice(-4)}`;
    await page.getByPlaceholder("Squad name...").fill(presetName);
    await page.getByRole("button", { name: "Save Team" }).click();
    await expect(page.getByRole("button", { name: `${presetName} (1v1)` })).toBeVisible();
    await page.getByRole("button", { name: `Delete preset ${presetName}` }).click();

    // Switch format to 2v2 Doubles and start battle
    await page.getByRole("button", { name: "2v2 Doubles", exact: true }).click();
    await page.getByRole("button", { name: /Start 2v2 Doubles Battle/i }).click();

    await page.waitForURL(/\/battle\/[a-z0-9-]+/i);
    await expect(page.getByRole("heading", { name: /2v2 Doubles/i })).toBeVisible();

    // Verify 2v2 stage cards stay completely inside the battle stage container with zero horizontal clipping
    const overflowCount = await page.evaluate(() => {
      const stage = document.querySelector(".rounded-3xl");
      if (!stage) return -1;
      const stageRect = stage.getBoundingClientRect();
      const cards = stage.querySelectorAll(".rounded-2xl");
      let overflows = 0;
      cards.forEach((card) => {
        const r = card.getBoundingClientRect();
        if (r.right > stageRect.right + 2 || r.left < stageRect.left - 2) {
          overflows++;
        }
      });
      return overflows;
    });
    expect(overflowCount).toBe(0);
  });

  test("LAN Wi-Fi host info and PvP room invite URL render cleanly", async ({ page }) => {
    await page.goto("/");
    await expect(page.getByRole("button", { name: "Quick Play" })).toBeEnabled({ timeout: 15_000 });

    // Switch Quick Play opponent to Person (Create Room) and launch PvP room
    await page.getByRole("button", { name: "Person", exact: true }).click();
    await page.getByRole("button", { name: "Quick Play" }).click();

    await page.waitForURL(/\/battle\/[a-z0-9-]+/i);
    await expect(page.getByText("Waiting for Opponent", { exact: true })).toBeVisible();
    await expect(page.getByRole("button", { name: /Copy Invite Link/i })).toBeVisible();
  });
});
