# SmartDesk

[![CI](https://github.com/otavio-espindola/smartdesk/actions/workflows/ci.yml/badge.svg)](https://github.com/otavio-espindola/smartdesk/actions/workflows/ci.yml)

**Demo pública:** [smartdesk-demo.onrender.com](https://smartdesk-demo.onrender.com) — hospedada no Render com PostgreSQL no Neon. No plano gratuito o serviço hiberna após inatividade, então a primeira visita pode levar cerca de um minuto. Use uma das contas de demonstração abaixo.

> Alternativa via Codespaces: [smartdesk-demo-96x5g9xrrqv53pq45-5173.app.github.dev](https://smartdesk-demo-96x5g9xrrqv53pq45-5173.app.github.dev) (na primeira abertura o GitHub exibe um aviso de acesso; clique em **Continue**).

Central de atendimento (helpdesk) com **IA assistiva**: clientes abrem e acompanham
chamados, atendentes gerenciam a fila e administradores medem o serviço.

Projeto pessoal de portfólio: sistema completo, porém sem a complexidade operacional
de um produto empresarial. Backend Java + Spring Boot, frontend Vue 3 + TypeScript,
PostgreSQL, autenticação JWT e IA com aprovação humana.

## Interface

Visual editorial: papel quente, fios de 1px, tipografia serifada nos títulos e um único
acento terracota para urgência e estado. Sem gradientes, sombras difusas ou cartões
arredondados genéricos.

| Acesso | Indicadores |
|---|---|
| ![Tela de acesso](docs/screenshots/login.png) | ![Painel de indicadores](docs/screenshots/dashboard.png) |

![Fila de atendimento](docs/screenshots/fila.png)

### Fluxo principal — abrir chamado, IA sugerir, atendente aceitar

![Cliente abre um chamado; atendente assume e aceita as sugestões da IA](docs/media/fluxo-chamado-ia.gif)

## Funcionalidades

**Usuários e acesso**
- Três perfis: administrador, atendente e cliente (auto-cadastro só de cliente).
- JWT de curta duração + refresh token rotativo em cookie `httpOnly`.
- Ativação/desativação e troca de perfil com efeito imediato.
- Rate limit de login e senhas com BCrypt.

**Chamados**
- Abertura com título, descrição, categoria, prioridade e anexos.
- Protocolo `SD-ANO-NÚMERO`, fila com filtros, busca e paginação.
- Ciclo de vida: `ABERTO → EM_ATENDIMENTO → AGUARDANDO_CLIENTE → RESOLVIDO → FECHADO`,
  com cancelamento, reabertura (cliente em até 7 dias) e fechamento automático após
  7 dias resolvido.
- Mensagens públicas e notas internas, anexos com download autenticado.
- Histórico/auditoria de cada alteração, append-only garantido por trigger no Postgres.

**Indicadores**
- Total, abertos, resolvidos, cancelados, tempo médio de resolução.
- Chamados por categoria, desempenho por atendente, evolução mensal.
- Atrasados, em risco (vencem em 24h) e cumprimento de SLA.
- Taxa de aceite das sugestões de IA.

**Inteligência artificial**
- Classificação automática de categoria e estimativa de urgência.
- Sugestão de resposta e resumo do atendimento.
- Toda sugestão passa por aceite humano; a IA nunca aplica decisões sozinha.
- Provedor `mock` para demo/testes e integração com qualquer API compatível com OpenAI.

## Stack

| Camada | Tecnologia |
|---|---|
| Backend | Java 21, Spring Boot 3.5 (Web, Security, Data JPA, Validation), Flyway |
| Banco | PostgreSQL 16 |
| Frontend | Vue 3, TypeScript, Vite, Pinia, Vue Router, PrimeVue, ECharts |
| IA | Sem Spring AI: interface própria `AiProvider` + API compatível com OpenAI |
| Testes | JUnit 5, Mockito, Testcontainers, ArchUnit, Vitest, Playwright |
| Infra | Docker Compose, GitHub Actions, Dev Container (Codespaces) |

## Segurança e produção

- A demo local usa as credenciais seed apenas com `SEED_ENABLED=true`.
- Nunca use o `JWT_SECRET` de demonstração fora da máquina local.
- Para iniciar o perfil produtivo: copie `.env.example` para `.env`, defina `JWT_SECRET`, `DB_USERNAME`, `DB_PASSWORD` e `CORS_ALLOWED_ORIGINS`, depois execute `docker compose -f docker-compose.prod.yml up -d --build`.
- O profile `prod` desabilita Swagger/seed, exige cookie seguro e falha o boot quando a configuração é insegura.
- PostgreSQL e backend não são publicados diretamente pelo compose de produção; apenas o frontend expõe a porta HTTP 80 (recomenda-se TLS terminado por proxy reverso).

### Deploy público (Render + Neon)

O repositório traz um blueprint (`render.yaml`) e uma imagem única (`Dockerfile.render`) com SPA, API e nginx na mesma origem.

1. Crie um PostgreSQL no [Neon](https://neon.tech) e copie host, banco, usuário e senha.
2. No [Render](https://render.com), escolha **New → Blueprint**, selecione este repositório e preencha:
   - `DB_URL`: `jdbc:postgresql://<host-do-neon>/<banco>?sslmode=require`
   - `DB_USERNAME` e `DB_PASSWORD`: credenciais do Neon
3. O blueprint usa o profile `demo` (dados de demonstração via seed, cookie seguro e `JWT_SECRET` gerado pelo Render). O primeiro deploy roda as migrações Flyway e popula o banco.
4. No plano gratuito o serviço hiberna após inatividade; a primeira visita pode levar cerca de um minuto.

Para gerar a imagem localmente: `docker build -f Dockerfile.render -t smartdesk-demo .`

## Arquitetura

```
Vue SPA (Vite · Pinia · PrimeVue · ECharts)
        │  JSON/HTTPS · JWT
Spring Boot — monólito modular (pacotes por domínio)
  auth · users · tickets · ai · analytics · audit · common · config
        │  JPA + Flyway
PostgreSQL 16

IA: AiProvider ── openai-compatible (OpenAI/Groq/OpenRouter/Ollama)
               └─ mock determinístico (demo offline)
```

```
smartdesk/
├─ backend/                  Spring Boot
│  ├─ src/main/java/com/smartdesk/{auth,users,tickets,ai,analytics,audit,common,config,seed}
│  ├─ src/main/resources/db/migration/   Flyway (V1..V3)
│  ├─ src/main/resources/prompts/        prompts versionados
│  └─ src/test/java/                    unitários, integração (Testcontainers), ArchUnit
├─ frontend/                 Vue 3 + TS
│  ├─ src/api · stores · router · components · layouts · views
│  ├─ tests/unit/            Vitest
│  └─ e2e/                   Playwright
├─ docs/adr/                 decisões de arquitetura
├─ .devcontainer/            Codespaces
└─ docker-compose.yml
```

Mais detalhes nas [ADRs](docs/adr/README.md).

## Como rodar

### Opção 1 — Codespaces (GitHub)

1. Suba o repositório para o GitHub.
2. **Code → Codespaces → Create codespace**. O `.devcontainer` usa a imagem universal (Node e Docker já inclusos) e instala Java 21 + Maven.
3. No terminal:

```bash
cp .env.example .env
docker compose up -d --build
```

4. Na aba **Ports**, abra a porta `5173` (SPA). A API e o Swagger ficam na `8080`.
5. Para link público de demo: `gh codespace ports visibility 5173:public -c <codespace>` (ou botão direito na porta → Port Visibility → Public).

> **Ao abrir a URL pública pela primeira vez**, o GitHub mostra o aviso
> *"Codespaces Access Port — You are about to access a development port..."*.
> Clique em **Continue** — sem isso o site não carrega.

> **CORS:** o navegador envia `Origin` em todo `POST`, inclusive same-origin. Além disso,
> o proxy de portas do Codespaces **reescreve** esse header para `https://localhost:5173`
> antes de chegar ao backend. Por isso `CORS_ALLOWED_ORIGINS` precisa conter:
> `http://localhost:5173` (dev local), `https://localhost:5173` (proxy do Codespace)
> e `https://*.app.github.dev` (URL pública). Esses valores já vêm no `.env.example`
> e no `docker-compose.yml`. Se você tinha um `.env` antigo, atualize e rode:
> ```bash
> docker compose up -d --force-recreate backend
> ```

> O site "hospedado" no Codespace é uma demo: para de responder quando o Codespace para.
> Os dados sobrevivem enquanto o Codespace existir (volumes nomeados). Ao reiniciar o
> Codespace, rode `docker compose up -d` (as imagens já estão em cache).

### Opção 2 — Docker Compose local

Pré-requisitos: Docker + Docker Compose.

```bash
cp .env.example .env
docker compose up --build
```

- SPA: http://localhost:5173
- API: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html
- PostgreSQL: `localhost:5432` (`smartdesk` / `smartdesk`)

### Opção 3 — Desenvolvimento sem containers

Requer Java 21, Maven, Node 22 e um PostgreSQL 16 acessível.

```bash
# banco
docker compose up -d db

# backend
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
# ou: SEED_ENABLED=true mvn spring-boot:run

# frontend (outro terminal)
cd frontend
npm install
npm run dev
```

O Vite faz proxy de `/api` para `http://localhost:8080`.

## Contas de demonstração

Com `SEED_ENABLED=true` (padrão do Docker Compose), o banco é populado com 6 meses de
histórico (~180 chamados). Senha de todos: **`SmartDesk@123`**.

| Perfil | E-mail |
|---|---|
| Administrador | `admin@smartdesk.dev` |
| Atendente | `bruno@smartdesk.dev` (também carla, diego, elisa, felipe) |
| Cliente | `joao@cliente.dev` (e mais 11 clientes) |

O seed só roda em banco vazio.

## Configuração de IA

```env
AI_PROVIDER=mock        # padrão da demo; sem chave de API
AI_BASE_URL=https://api.openai.com/v1
AI_API_KEY=             # obrigatória quando AI_PROVIDER != mock
AI_MODEL=gpt-4o-mini
```

Para usar um modelo real, defina `AI_PROVIDER=openai` (qualquer endpoint compatível com
o formato de chat da OpenAI) e `AI_API_KEY`. Nada é aplicado sem o aceite do atendente.

## Testes

```bash
# backend: unitários + integração (Testcontainers exige Docker) + ArchUnit
cd backend && mvn verify

# frontend: unitários
cd frontend && npm run test:unit -- --run

# frontend: e2e (exige a stack rodando em http://localhost:5173)
cd frontend && npm run test:e2e
```

Sem Docker, os testes de integração são automaticamente ignorados
(`@Testcontainers(disabledWithoutDocker = true)`) e `mvn verify` continua passando.

## Documentação da API

Com o backend no ar: [Swagger UI](http://localhost:8080/swagger-ui.html) e o OpenAPI em
`/v3/api-docs`. Autentique-se em `POST /api/v1/auth/login` e use o access token como
Bearer no Swagger.

## Decisões e limitações

- SLA conta horas corridas a partir da abertura, com prazo por prioridade
  (Crítica 4h, Alta 8h, Média 24h, Baixa 72h), configurável pelo admin.
- Sem "esqueci minha senha", verificação de e-mail ou notificações externas.
- Anexos em disco local (volume), sem antivírus; download sempre autenticado.
- IA em `mock` por padrão; a base de conhecimento com RAG fica no roadmap.
- Interface em pt-BR, sem i18n.
- Single tenant, sem SSO ou login social.

## Roadmap

- Base de conhecimento + RAG (pgvector) com citação da fonte na resposta sugerida.
- Notificações por e-mail.
- Exportação de indicadores em CSV.
- Storage S3/R2 para anexos em produção.
