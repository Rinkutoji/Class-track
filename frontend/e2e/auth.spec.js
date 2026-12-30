import { expect, test } from '@playwright/test';

const DEMO_PASSWORD = process.env.DEMO_PASSWORD;
const ADMIN_USERNAME = process.env.ADMIN_USERNAME;
const ADMIN_INITIAL_PASSWORD = process.env.ADMIN_INITIAL_PASSWORD;

async function signIn(page, username, password) {
  await page.getByLabel('Username or student code').fill(username);
  await page.getByLabel('Password', { exact: true }).fill(password);
  await page.getByRole('button', { name: 'Sign in' }).click();
}

const heading = (page, name) => page.getByRole('heading', { name });

for (const [role, username, home] of [
  ['teacher', 'teacher1', 'Teacher home'],
  ['student', 'S001', 'Student home'],
]) {
  test(`${role}: sign in, stay signed in after reload, sign out`, async ({ page, context }) => {
    await page.goto('/');
    await signIn(page, username, DEMO_PASSWORD);
    await expect(heading(page, home)).toBeVisible();

    const [cookie] = await context.cookies('http://localhost:4173/api/v1/auth/refresh');
    expect(cookie).toMatchObject({ httpOnly: true, sameSite: 'Strict' });
    expect(await page.evaluate(() => document.cookie + localStorage.length)).toBe('0');

    await page.reload();
    await expect(heading(page, home)).toBeVisible();

    await page.goto('/admin');
    await expect(heading(page, 'You do not have access to this page')).toBeVisible();

    await page.getByRole('button', { name: 'Sign out' }).click();
    await expect(heading(page, 'Sign in')).toBeVisible();
    await page.reload();
    await expect(heading(page, 'Sign in')).toBeVisible();
  });
}

test('student sees their own profile from the API', async ({ page }) => {
  await page.goto('/');
  await signIn(page, 'S001', DEMO_PASSWORD);
  await expect(page.getByText('Student profile')).toBeVisible();
  await expect(page.getByRole('definition').filter({ hasText: /^S001$/ }).first()).toBeVisible();
});

test('two tabs can restore the session at the same time', async ({ page, context }) => {
  await page.goto('/');
  await signIn(page, 'teacher1', DEMO_PASSWORD);
  await expect(heading(page, 'Teacher home')).toBeVisible();

  const second = await context.newPage();
  await second.goto('/');
  await Promise.all([page.reload(), second.reload()]);

  await expect(heading(page, 'Teacher home')).toBeVisible();
  await expect(heading(second, 'Teacher home')).toBeVisible();
});

test('signing out in one tab signs out the others', async ({ page, context }) => {
  await page.goto('/');
  await signIn(page, 'teacher1', DEMO_PASSWORD);
  await expect(heading(page, 'Teacher home')).toBeVisible();
  const second = await context.newPage();
  await second.goto('/');
  await expect(heading(second, 'Teacher home')).toBeVisible();

  await page.getByRole('button', { name: 'Sign out' }).click();

  await expect(heading(second, 'Sign in')).toBeVisible();
});

test('first administrator must change the password', async ({ page }) => {
  await page.goto('/');
  await signIn(page, ADMIN_USERNAME, ADMIN_INITIAL_PASSWORD);
  await expect(heading(page, 'Change password')).toBeVisible();

  const next = `${ADMIN_INITIAL_PASSWORD}-changed`;
  await page.getByLabel('Current password', { exact: true }).fill(ADMIN_INITIAL_PASSWORD);
  await page.getByLabel('New password', { exact: true }).fill(next);
  await page.getByLabel('Confirm new password', { exact: true }).fill(next);
  await page.getByRole('button', { name: 'Save new password' }).click();
  await expect(heading(page, 'Administrator home')).toBeVisible();
});
