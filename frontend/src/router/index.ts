import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { homeFor } from '@/utils/format'
import type { Role } from '@/api/types'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/portal' },
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { public: true } },
    { path: '/register', name: 'register', component: () => import('@/views/RegisterView.vue'), meta: { public: true } },
    {
      path: '/portal',
      component: () => import('@/layouts/PortalLayout.vue'),
      meta: { roles: ['CLIENTE'] },
      children: [
        { path: '', name: 'portal-tickets', component: () => import('@/views/portal/PortalTicketsView.vue'), meta: { title: 'Meus chamados' } },
        { path: 'new', name: 'portal-new-ticket', component: () => import('@/views/portal/NewTicketView.vue'), meta: { title: 'Novo chamado' } },
        { path: 'tickets/:id', name: 'portal-ticket', component: () => import('@/views/portal/PortalTicketDetailView.vue'), meta: { title: 'Detalhe do chamado' } }
      ]
    },
    {
      path: '/desk',
      component: () => import('@/layouts/DeskLayout.vue'),
      meta: { roles: ['ATENDENTE', 'ADMIN'] },
      children: [
        { path: '', name: 'desk-queue', component: () => import('@/views/desk/DeskQueueView.vue'), meta: { title: 'Fila de atendimento' } },
        { path: 'indicators', name: 'desk-indicators', component: () => import('@/views/desk/DeskIndicatorsView.vue'), meta: { title: 'Meus indicadores' } },
        { path: 'tickets/:id', name: 'desk-ticket', component: () => import('@/views/desk/DeskTicketView.vue'), meta: { title: 'Atendimento' } }
      ]
    },
    {
      path: '/admin',
      component: () => import('@/layouts/AdminLayout.vue'),
      meta: { roles: ['ADMIN'] },
      children: [
        { path: '', name: 'admin-dashboard', component: () => import('@/views/admin/AdminDashboardView.vue'), meta: { title: 'Indicadores' } },
        { path: 'users', name: 'admin-users', component: () => import('@/views/admin/AdminUsersView.vue'), meta: { title: 'Usuários' } },
        { path: 'categories', name: 'admin-categories', component: () => import('@/views/admin/AdminCategoriesView.vue'), meta: { title: 'Categorias' } },
        { path: 'sla', name: 'admin-sla', component: () => import('@/views/admin/AdminSlaView.vue'), meta: { title: 'Políticas de SLA' } },
        { path: 'audit', name: 'admin-audit', component: () => import('@/views/admin/AdminAuditView.vue'), meta: { title: 'Auditoria' } }
      ]
    },
    { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFoundView.vue'), meta: { public: true } }
  ]
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (!auth.initialized) {
    await auth.restore()
  }

  if (to.meta.public) {
    if (auth.isAuthenticated && (to.name === 'login' || to.name === 'register')) {
      return homeFor(auth.user!.role)
    }
    return true
  }

  if (!auth.isAuthenticated) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  const roles = to.meta.roles as Role[] | undefined
  if (roles && !roles.includes(auth.user!.role)) {
    return homeFor(auth.user!.role)
  }
  return true
})

export default router
