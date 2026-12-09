import type { AiSuggestionKind, Role, TicketPriority, TicketStatus } from '@/api/types'

export const statusLabels: Record<TicketStatus, string> = {
  ABERTO: 'Aberto',
  EM_ATENDIMENTO: 'Em atendimento',
  AGUARDANDO_CLIENTE: 'Aguardando cliente',
  RESOLVIDO: 'Resolvido',
  FECHADO: 'Fechado',
  CANCELADO: 'Cancelado'
}

export const statusSeverity: Record<TicketStatus, 'success' | 'info' | 'warn' | 'danger' | 'secondary' | 'contrast'> = {
  ABERTO: 'info',
  EM_ATENDIMENTO: 'warn',
  AGUARDANDO_CLIENTE: 'contrast',
  RESOLVIDO: 'success',
  FECHADO: 'secondary',
  CANCELADO: 'danger'
}

export const priorityLabels: Record<TicketPriority, string> = {
  BAIXA: 'Baixa',
  MEDIA: 'Média',
  ALTA: 'Alta',
  CRITICA: 'Crítica'
}

export const prioritySeverity: Record<TicketPriority, 'success' | 'info' | 'warn' | 'danger' | 'secondary' | 'contrast'> = {
  BAIXA: 'success',
  MEDIA: 'info',
  ALTA: 'warn',
  CRITICA: 'danger'
}

export const roleLabels: Record<Role, string> = {
  ADMIN: 'Administrador',
  ATENDENTE: 'Atendente',
  CLIENTE: 'Cliente'
}

export const aiKindLabels: Record<AiSuggestionKind, string> = {
  CLASSIFICACAO: 'Classificação',
  PRIORIDADE: 'Urgência',
  RESPOSTA: 'Resposta sugerida',
  RESUMO: 'Resumo'
}

export function roleLabel(role?: Role | null): string {
  return role ? roleLabels[role] : ''
}

const auditActionLabels: Record<string, string> = {
  TICKET_CRIADO: 'Chamado criado',
  TICKET_STATUS_ALTERADO: 'Estado alterado',
  TICKET_ATRIBUIDO: 'Responsável alterado',
  TICKET_CATEGORIA_ALTERADA: 'Categoria alterada',
  TICKET_PRIORIDADE_ALTERADA: 'Prioridade alterada',
  MENSAGEM_ADICIONADA: 'Mensagem pública',
  NOTA_INTERNA_ADICIONADA: 'Nota interna',
  ANEXO_ADICIONADO: 'Anexo adicionado',
  ANEXO_INTERNO_ADICIONADO: 'Anexo interno adicionado',
  IA_SUGERIDA: 'Sugestão de IA gerada',
  IA_ACEITA: 'Sugestão de IA aceita',
  IA_REJEITADA: 'Sugestão de IA rejeitada'
}

export function auditActionLabel(action: string): string {
  return auditActionLabels[action] ?? action
}

export function homeFor(role: Role): string {
  if (role === 'ADMIN') return '/admin'
  if (role === 'ATENDENTE') return '/desk'
  return '/portal'
}

export function formatDateTime(iso?: string | null): string {
  if (!iso) return '—'
  return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' }).format(new Date(iso))
}

export function formatDate(iso?: string | null): string {
  if (!iso) return '—'
  return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short' }).format(new Date(iso))
}

export function formatHours(hours?: number | null): string {
  if (hours === null || hours === undefined) return '—'
  if (hours < 24) return `${hours.toFixed(1)} h`
  return `${(hours / 24).toFixed(1)} d`
}

export function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

export function formatPercent(value: number): string {
  return `${Math.round(value * 100)}%`
}

export function initialsOf(name?: string | null): string {
  if (!name) return '?'
  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase() ?? '')
    .join('')
}
