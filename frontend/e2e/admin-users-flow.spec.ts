import { expect, test } from '@playwright/test'

test.describe('Fluxo administrativo de usuários', () => {
  test('abre o cadastro de usuários e mostra o aviso de devolução à fila', async ({ page }) => {
    await page.goto('/login')
    await page.getByLabel('E-mail').fill('admin@smartdesk.dev')
    await page.locator('input[type="password"]').fill('SmartDesk@123')
    await page.getByRole('button', { name: 'Entrar' }).click()

    await expect(page).toHaveURL(/\/admin/)
    await page.goto('/admin/users')

    await expect(page.getByRole('button', { name: 'Novo usuário' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Usuários' })).toBeVisible()

    const search = page.getByPlaceholder('Buscar por nome ou e-mail')
    await search.fill('bruno@smartdesk.dev')
    await search.press('Enter')

    const brunoRow = page.locator('tr', { hasText: 'bruno@smartdesk.dev' })
    await expect(brunoRow).toBeVisible()
    await brunoRow.getByRole('button', { name: 'Editar' }).click()

    const dialog = page.getByRole('dialog')
    await expect(dialog).toBeVisible()
    const warning = dialog.getByText(/chamados abertos deste usuário/i)
    await expect(warning).toBeHidden()

    // desativar um atendente devolve os chamados dele para a fila
    await dialog.locator('#user-active').click({ force: true })
    await expect(warning).toBeVisible()
  })
})
