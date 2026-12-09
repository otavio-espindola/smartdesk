# ADR 0002 — Autenticação com JWT curto + refresh token em cookie

## Contexto

O sistema precisa de autenticação segura sem sessão em servidor, e o frontend é uma SPA
separada do backend em desenvolvimento. Access tokens de vida longa em `localStorage`
são fáceis de usar, porém expostos a XSS.

## Decisão

- **Access token JWT** (HS256), 15 minutos, mantido apenas em memória no frontend.
- **Refresh token opaco** (32 bytes aleatórios), 7 dias, em cookie `httpOnly`,
  `SameSite=Strict`, caminho restrito a `/api/v1/auth`.
- O refresh token é armazenado **hasheado** (SHA-256) no banco, com **família** e rotação
  a cada uso. Reuso fora de uma janela de graça de 30s revoga a família inteira.
- A cada request o backend recarrega `role` e `active` do usuário, então desativar ou
  mudar o perfil vale imediatamente, sem esperar o token expirar.
- Rate limit de login (5 tentativas / 5 min por e-mail + IP) e BCrypt custo 12.

## Alternativas consideradas

- **JWT em localStorage**: simples, mas vulnerável a XSS.
- **Sessão em servidor**: válida, porém menos interessante para demonstrar JWT e não
  escala horizontalmente sem store compartilhado.

## Consequências

- Frontend precisa renovar o token (interceptor no Axios) e tratar a corrida de abas
  concorrentes (janela de graça no refresh).
- Sem HTTPS, o cookie deve ficar com `secure=false` apenas em desenvolvimento
  (`COOKIE_SECURE=false`).
- Não há "esqueci minha senha" nesta versão.
