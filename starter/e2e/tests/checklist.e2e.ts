import { test } from '@e2e-dev/mobile';
import { expect } from 'e2e';

test('Detail edits update the list, and a fresh session starts clean', async ({ device, screen }) => {
  const progress = screen.getByTestId('items.progress');
  const first = screen.getByTestId('items.row.read');
  const toggle = screen.getByTestId('item.completed');
  const offline = screen.getByTestId('item.offline');
  const retry = screen.getByTestId('item.retry');
  const reset = screen.getByTestId('items.reset');

  await device.openApp('dev.example.contextstarter', { relaunch: true });
  await expect(progress).toHaveText('0 of 2 completed');
  await first.tap();
  await offline.tap();
  await toggle.tap();
  await expect(retry).toBeVisible();
  await device.back();
  await expect(progress).toHaveText('0 of 2 completed');
  await first.tap();
  await expect(retry).toBeVisible();
  await offline.tap();
  await retry.tap();
  await device.back();
  await expect(progress).toHaveText('1 of 2 completed');
  await first.tap();
  await toggle.tap();
  await device.back();
  await expect(progress).toHaveText('0 of 2 completed');
  await screen.getByTestId('items.row.walk').tap();
  await toggle.tap();
  await device.back();
  await expect(progress).toHaveText('1 of 2 completed');
  await reset.tap();
  await expect(progress).toHaveText('0 of 2 completed');
});
