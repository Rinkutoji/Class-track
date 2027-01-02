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

// Runs after the test above, which set the administrator's own password.
test('administrator sets up a class and the new student signs in', async ({ page }) => {
  await page.goto('/');
  await signIn(page, ADMIN_USERNAME, `${ADMIN_INITIAL_PASSWORD}-changed`);
  await expect(heading(page, 'Administrator home')).toBeVisible();

  const menu = page.getByRole('navigation', { name: 'Administration' });
  const field = (name) => page.getByLabel(name, { exact: true });
  const temporary = 'Temporary-passw0rd-1';

  await menu.getByRole('link', { name: 'Academic years' }).click();
  await page.getByRole('button', { name: 'Add year' }).click();
  await field('Name').fill('2026-2027');
  await field('Start date').fill('2026-11-01');
  await field('End date').fill('2027-08-31');
  await page.getByRole('button', { name: 'Save' }).click();
  await page.getByRole('button', { name: 'Activate 2026-2027' }).click();
  await expect(page.getByRole('button', { name: 'Close 2026-2027' })).toBeVisible();

  await menu.getByRole('link', { name: 'Teachers' }).click();
  await page.getByRole('button', { name: 'Add teacher' }).click();
  await field('Username').fill('dara');
  await field('Full name').fill('Dara Sok');
  await field('Teacher code').fill('T100');
  await field('Temporary password').fill(temporary);
  await page.getByRole('button', { name: 'Save' }).click();
  await expect(page.getByText(/Dara Sok was added/)).toBeVisible();

  await menu.getByRole('link', { name: 'Students' }).click();
  await page.getByRole('button', { name: 'Add student' }).click();
  await field('Student code').fill('S100');
  await field('Full name').fill('Nita Chan');
  await field('Temporary password').fill(temporary);
  await page.getByRole('button', { name: 'Save' }).click();
  await expect(page.getByText(/Nita Chan was added/)).toBeVisible();

  await menu.getByRole('link', { name: 'Classes' }).click();
  await page.getByRole('button', { name: 'Add class' }).click();
  await field('Class name').fill('10A');
  await page.getByRole('button', { name: 'Save' }).click();
  await page.getByRole('link', { name: /10A/ }).click();
  await field('Homeroom teacher').selectOption({ label: 'Dara Sok (T100)' });
  await page.getByRole('button', { name: 'Add Nita Chan' }).click();
  await expect(heading(page, 'Students (1)')).toBeVisible();

  await page.reload();
  await expect(heading(page, 'Students (1)')).toBeVisible();
  await expect(field('Homeroom teacher').locator('option:checked')).toHaveText('Dara Sok (T100)');

  await page.getByRole('button', { name: 'Sign out' }).click();
  await signIn(page, 'S100', temporary);
  await expect(heading(page, 'Change password')).toBeVisible();
});

test('a homeroom teacher sets up a subject and records a score', async ({ page }) => {
  const field = (name) => page.getByLabel(name, { exact: true });
  const signOut = () => page.getByRole('button', { name: 'Sign out' }).click();

  // The administrator divides the year into semesters and months.
  await page.goto('/');
  await signIn(page, ADMIN_USERNAME, `${ADMIN_INITIAL_PASSWORD}-changed`);
  await page.getByRole('navigation', { name: 'Administration' }).getByRole('link', { name: 'Academic years' }).click();
  await page.getByRole('button', { name: 'Grading periods of 2026-2027' }).click();
  await field('Semester 2 starts in').selectOption('2027-04-01');
  await page.getByRole('button', { name: 'Create periods' }).click();
  await expect(page.getByText(/Semester 2: 2027-04-01/)).toBeVisible();
  await signOut();

  await signIn(page, 'dara', 'Temporary-passw0rd-1');
  await field('Current password').fill('Temporary-passw0rd-1');
  await field('New password').fill('Teacher-own-passw0rd');
  await field('Confirm new password').fill('Teacher-own-passw0rd');
  await page.getByRole('button', { name: 'Save new password' }).click();
  await expect(heading(page, 'Teacher home')).toBeVisible();

  const menu = page.getByRole('navigation', { name: 'Teaching' });
  await menu.getByRole('link', { name: 'Subjects' }).click();
  await page.getByRole('button', { name: 'Add subject' }).click();
  await field('Code').fill('E2E');
  await field('Name').fill('Physics');
  await page.getByRole('button', { name: 'Save' }).click();
  await expect(page.getByRole('button', { name: 'Edit Physics' })).toBeVisible();

  await menu.getByRole('link', { name: 'My classes' }).click();
  await page.getByRole('link', { name: /Class 10A/ }).click();
  await field('Subject').selectOption({ label: 'Physics (E2E)' });
  await page.getByRole('button', { name: 'Add', exact: true }).click();
  await field('Add a teacher to Physics').selectOption({ label: 'Dara Sok (T100)' });
  await page.getByRole('link', { name: 'Scores of Physics' }).click();

  await page.getByRole('button', { name: 'Add monthly work' }).click();
  await field('Type').selectOption('QUIZ');
  await field('Month').selectOption({ label: 'November 2026 (2026-11-01 to 2026-11-30)' });
  await field('Title').fill('First quiz');
  await field('Maximum score').fill('10');
  await field('Date').fill('2026-11-20');
  await page.getByRole('button', { name: 'Save' }).click();
  await page.getByRole('link', { name: 'First quiz' }).click();

  const score = field('Score of Nita Chan (S100)');
  await score.fill('8.5');
  await page.getByRole('button', { name: 'Save scores' }).click();
  await expect(page.getByText('Saved 1 score')).toBeVisible();
  await page.reload();
  await expect(score).toHaveValue('8.5');
  await page.getByRole('button', { name: 'Show change history' }).click();
  await expect(page.getByText('Nita Chan: blank → 8.5')).toBeVisible();
});
