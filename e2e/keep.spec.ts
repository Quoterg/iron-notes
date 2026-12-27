import { expect, test } from '@playwright/test';
import { closeSync, openSync, rmSync, truncateSync } from 'node:fs';

test('a comment left with Back is saved, and can be undone', async ({ page }) => {
  await page.goto('./');
  await page.getByRole('button', { name: 'Comment', exact: true }).click();
  await page.getByRole('textbox', { name: 'Comment' }).fill('Slept badly');
  await page.goBack();
  await expect(page.getByText('Comment saved.')).toBeVisible();
  await expect(page.getByText('Slept badly')).toBeVisible();
  await page.getByRole('button', { name: 'Undo' }).click();
  await expect(page.getByText('Slept badly')).toHaveCount(0);
});

test('a deleted routine comes back with Undo', async ({ page }) => {
  page.on('dialog', (d) => void d.accept());
  await page.goto('./');
  await page.getByRole('button', { name: 'Routines', exact: true }).click();
  await page.getByPlaceholder('Routine name').fill('Push');
  await page.getByRole('button', { name: '+ New routine' }).click();
  await page.getByRole('button', { name: 'Delete routine' }).click();
  await expect(page.getByText('Routine deleted.')).toBeVisible();
  await expect(page.getByRole('button', { name: /^Push/ })).toHaveCount(0);
  await page.getByRole('button', { name: 'Undo' }).click();
  await expect(page.getByRole('button', { name: /^Push/ })).toBeVisible();
});

test('a far too big file is refused before it is read', async ({ page }, info) => {
  const path = info.outputPath('huge.csv');
  closeSync(openSync(path, 'w'));
  truncateSync(path, 65 * 1024 * 1024); // sparse: takes no disk space
  await page.goto('./');
  await page.getByRole('button', { name: 'Settings', exact: true }).click();
  await page.getByLabel('Import from FitNotes (CSV)').setInputFiles(path);
  await expect(page.getByText('This file is too big to import (over 64 MB).')).toBeVisible();
  rmSync(path);
});
