import { expect, test } from '@playwright/test'

test.describe('Fluxo do cliente', () => {
  test('abre um chamado e o vê no detalhe', async ({ page }) => {
    await page.goto('/login')
    await page.getByLabel('E-mail').fill('joao@cliente.dev')
    await page.locator('input[type="password"]').fill('SmartDesk@123')
    await page.getByRole('button', { name: 'Entrar' }).click()

    await expect(page).toHaveURL(/\/portal/)

    await page.goto('/portal/new')
    await page.getByLabel('Título').fill('Teste E2E: não consigo acessar')
    await page.getByLabel('Descrição').fill('Fluxo automatizado de teste do portal do cliente.')
    await page.getByRole('button', { name: 'Abrir chamado' }).click()

    await expect(page).toHaveURL(/\/portal\/tickets\//)
    await expect(page.getByText('Teste E2E: não consigo acessar')).toBeVisible()
  })
})
