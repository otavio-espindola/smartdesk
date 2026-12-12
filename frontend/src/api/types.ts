export type Role = 'ADMIN' | 'ATENDENTE' | 'CLIENTE'

export type TicketStatus =
  | 'ABERTO'
  | 'EM_ATENDIMENTO'
  | 'AGUARDANDO_CLIENTE'
  | 'RESOLVIDO'
  | 'FECHADO'
  | 'CANCELADO'

export type TicketPriority = 'BAIXA' | 'MEDIA' | 'ALTA' | 'CRITICA'

export type MessageVisibility = 'PUBLICA' | 'INTERNA'

export type AiSuggestionKind = 'CLASSIFICACAO' | 'PRIORIDADE' | 'RESPOSTA' | 'RESUMO'

export type AiSuggestionStatus = 'PENDENTE' | 'ACEITA' | 'REJEITADA' | 'INVALIDA'

export interface User {
  id: string
  name: string
  email: string
  role: Role
  active: boolean
  createdAt: string
}

export interface UserUpdateResponse {
  user: User
  releasedTickets: number
}

export interface UserRef {
  id: string
  name: string
  role: Role
}

export interface NamedRef {
  id: string
  name: string
}

export interface Attachment {
  id: string
  originalName: string
  contentType: string
  sizeBytes: number
  internal: boolean
  createdAt: string
}

export interface Message {
  id: string
  author: UserRef
  body: string
  visibility: MessageVisibility
  createdAt: string
}

export interface TicketSummary {
  id: string
  protocol: string
  title: string
  status: TicketStatus
  priority: TicketPriority
  category: NamedRef | null
  requester: UserRef
  assignee: UserRef | null
  slaDueAt: string | null
  overdue: boolean
  reopenCount: number
  createdAt: string
  updatedAt: string
}

export interface TicketDetail {
  ticket: TicketSummary
  description: string
  messages: Message[]
  attachments: Attachment[]
  canReopen: boolean
}

export interface TicketEvent {
  id: string
  action: string
  actorName: string | null
  createdAt: string
  details: Record<string, unknown>
}

export interface AiSuggestion {
  id: string
  ticketId: string
  kind: AiSuggestionKind
  status: AiSuggestionStatus
  payload: Record<string, unknown>
  provider: string
  model: string
  createdAt: string
  decidedAt: string | null
}

export interface Category {
  id: string
  name: string
  description: string | null
  active: boolean
}

export interface SlaPolicy {
  priority: TicketPriority
  resolutionHours: number
  active: boolean
}

export interface AuditEntry {
  id: string
  action: string
  actorId: string | null
  actorName: string | null
  ticketId: string | null
  details: Record<string, unknown>
  createdAt: string
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface Overview {
  total: number
  open: number
  resolved: number
  closed: number
  cancelled: number
  avgResolutionHours: number | null
  overdue: number
  aiAcceptanceRate: number
  aiAccepted: number
  aiRejected: number
}

export interface CategoryCount {
  category: string
  count: number
}

export interface AgentPerformance {
  agentId: string
  agentName: string
  assigned: number
  resolved: number
  avgResolutionHours: number | null
  overdue: number
}

export interface MonthlyPoint {
  month: string
  created: number
  resolved: number
}

export interface SlaStats {
  complianceRate: number
  resolvedInSla: number
  resolvedLate: number
  openOverdue: number
  atRisk: number
}
