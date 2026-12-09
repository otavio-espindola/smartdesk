# ADR 0001 — Monólito modular

## Contexto

O SmartDesk é um projeto pessoal de portfólio que precisa ser completo (backend, frontend,
integração de IA, testes, documentação), mas simples de executar e evoluir por uma pessoa.
O domínio tem fronteiras naturais: usuários, chamados, IA, indicadores e auditoria.

## Decisão

Um único deployable Spring Boot, organizado por domínio em pacotes
(`auth`, `users`, `tickets`, `ai`, `analytics`, `audit`), com uma única SPA Vue.
Cada módulo tem controller → service → repository próprios e se comunica com os outros
por interfaces de serviço e eventos de aplicação (ex.: `TicketCreatedEvent`).
Um teste ArchUnit garante que os pacotes de domínio não formem ciclos.

## Alternativas consideradas

- **Microserviços**: descartado. Adiciona rede, deploy e consistência distribuída sem
  benefício para um projeto de uma pessoa.
- **Camadas globais** (`controllers/`, `services/`...): descartado. Dificulta enxergar
  fronteiras e favorece uma bola de lama.

## Consequências

- Um comando sobe o sistema inteiro; um contexto de testes cobre tudo.
- Módulos podem ser extraídos depois (o pacote `ai`, por exemplo, só depende de `tickets`).
- Exige disciplina: sem o teste ArchUnit, os pacotes podem se acoplar com o tempo.
