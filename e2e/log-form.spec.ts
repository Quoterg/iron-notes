import { expect, test } from '@playwright/test';

test('editing a logged set leaves the next set as it was typed; Clear can be undone', async ({ page }) => {
  await page.goto('./');
  const sheet = page.locator('div:not([hidden]) > .sheet');
  const weight = sheet.getByLabel('Weight (kg)', { exact: true });
  const reps = sheet.getByLabel('Reps', { exact: true });
  await page.getByRole('button', { name: 'Settings', exact: true }).click();
  await page.getByRole('button', { name: 'HIT', exact: true }).click();
  await page.getByRole('button', { name: 'Log', exact: true }).click();
  await page.getByRole('button', { name: 'Start a workout' }).click();
  await page.getByRole('searchbox').fill('flat barbell');
  await page.getByRole('button', { name: 'Flat Barbell Bench Press', exact: true }).click();

  // A warm-up, then the working weight typed for the next set.
  await weight.fill('40');
  await reps.fill('10');
  await sheet.getByRole('button', { name: 'Warm-up', exact: true }).click();
  await sheet.getByRole('button', { name: 'Save' }).click();
  await expect(sheet.locator('.sets li')).toHaveCount(1);
  await sheet.getByRole('button', { name: 'Working set', exact: true }).click();
  await weight.fill('80');
  await reps.fill('7');

  // Correct the warm-up: the form then shows the next set again, not the warm-up.
  await sheet.locator('.sets .set-row').click();
  await expect(weight).toHaveValue('40');
  await expect(weight).toBeInViewport();
  await reps.fill('9');
  await sheet.getByRole('button', { name: 'Update' }).click();
  await expect(sheet.locator('.sets li')).toContainText('40 kg × 9');
  await expect(weight).toHaveValue('80');
  await expect(reps).toHaveValue('7');
  await expect(sheet.getByRole('button', { name: 'Working set', exact: true })).toHaveAttribute('aria-pressed', 'true');

  await sheet.getByRole('button', { name: 'Clear' }).click();
  await expect(weight).toHaveValue('');
  // Undo with a logged set open: that set keeps its values, the next set gets the cleared ones back.
  await sheet.locator('.sets .set-row').click();
  await page.getByRole('button', { name: 'Undo' }).click();
  await expect(weight).toHaveValue('40');
  await sheet.locator('.sets .set-row').click();
  await expect(weight).toHaveValue('80');
  await sheet.getByRole('button', { name: 'Save' }).click();
  await expect(sheet.locator('.sets li')).toHaveCount(2);
  await expect(sheet.locator('.sets li').nth(1)).toContainText('80 kg × 7');
});

test('undo of a copied set never touches a logged one, nor lets it leak into the next', async ({ page }) => {
  await page.goto('./');
  const sheet = page.locator('div:not([hidden]) > .sheet');
  const weight = sheet.getByLabel('Weight (kg)', { exact: true });
  const reps = sheet.getByLabel('Reps', { exact: true });
  const log = async (w: string, r: string) => {
    await page.getByRole('button', { name: 'Start a workout' }).click();
    await page.getByRole('searchbox').fill('flat barbell');
    await page.getByRole('button', { name: 'Flat Barbell Bench Press', exact: true }).click();
    await weight.fill(w);
    await reps.fill(r);
    await sheet.getByRole('button', { name: 'Save' }).click();
    await expect(sheet.locator('.sets .set-row')).toHaveCount(1);
  };
  await page.getByRole('button', { name: 'Previous day' }).click();
  await log('60', '5');
  await page.getByRole('button', { name: /Back/ }).click();
  await page.getByRole('button', { name: 'Next day' }).click();
  await log('40', '10');
  const logged = sheet.locator('.sets .set-row').first();
  await weight.fill('80');
  await reps.fill('7');

  // Copy, then open the logged set, then Undo: the logged set is left alone.
  await sheet.locator('.prev-set').click();
  await expect(weight).toHaveValue('60');
  await logged.click();
  await page.getByRole('button', { name: 'Undo' }).click();
  await expect(weight).toHaveValue('40');
  await sheet.getByRole('button', { name: 'Update' }).click();
  await expect(logged).toContainText('40 kg × 10');
  await expect(weight).toHaveValue('80');

  // Open the logged set, copy, then Undo: back to what was typed, not the logged set's values.
  await logged.click();
  await sheet.locator('.prev-set').click();
  await page.getByRole('button', { name: 'Undo' }).click();
  await expect(weight).toHaveValue('80');
  await expect(reps).toHaveValue('7');
});
