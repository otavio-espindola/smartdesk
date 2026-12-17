import { expect, test } from '@playwright/test'

test.describe('Fluxo do atendente', () => {
  test('entra na fila e abre um chamado', async ({ page }) => {
    await page.goto('/login')
    await page.getByLabel('E-mail').fill('bruno@smartdesk.dev')
    await page.locator('input[type="password"]').fill('SmartDesk@123')
    await page.getByRole('button', { name: 'Entrar' }).click()

    await expect(page).toHaveURL(/\/desk/)

    const firstTicket = page.locator('.queue-table tbody tr').first()
    await expect(firstTicket).toBeVisible()
    await firstTicket.click()
    await expect(page).toHaveURL(/\/desk\/tickets\//)

    // atendente não pode cancelar chamados (regra do backend) — o botão não deve aparecer
    await expect(page.getByRole('button', { name: 'Cancelar' })).toHaveCount(0)
  })
})
