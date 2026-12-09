# ADR 0004 — Armazenamento de anexos abstraído, disco local por padrão

## Contexto

Chamados podem ter anexos (PDF, imagens, planilhas). O ambiente de demonstração roda via
Docker Compose ou Codespaces, sem garantia de serviço de storage externo. Um deploy futuro
pode querer S3/R2.

## Decisão

- Interface `StorageService` (`store`, `load`) no backend.
- Implementação `LocalStorageService`: arquivos em volume Docker, nome aleatório
  (UUID), download sempre via endpoint autenticado com verificação de acesso ao chamado.
- Validação na entrada: whitelist de MIME types, limite de 10 MB, nome original
  preservado apenas como metadado.
- Anexos marcados como `internal` não aparecem nem podem ser baixados por clientes.

## Alternativas consideradas

- **Salvar no banco (bytea)**: simples, mas incha o banco e backups.
- **S3 direto**: mais próximo de produção, porém exige credenciais e custo para a demo.

## Consequências

- Trocar para S3/R2 é implementar outra classe e mudar um bean.
- Em Codespaces, os anexos vivem enquanto o Codespace existir (volumes nomeados).
- Sem varredura antivírus; aceitável para demo, documentado como limitação.
