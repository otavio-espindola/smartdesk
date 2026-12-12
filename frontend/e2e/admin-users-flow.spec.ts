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

    const editButtons = page.getByRole('button', { name: 'Editar' })
    await expect(editButtons.first()).toBeVisible()
    await editButtons.first().click()

    await expect(page.getByText(/chamados abertos deste usuário/i)).toBeVisible()
  })
})
