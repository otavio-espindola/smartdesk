# ADR 0003 — IA assistiva com humano no loop

## Contexto

O diferencial do SmartDesk é usar IA para classificar chamados, estimar urgência,
sugerir respostas e resumir conversas. Uma IA que decide sozinha é arriscada: erra
categoria, exagera urgência e pode responder algo incorreto ao cliente.

## Decisão

- Toda chamada de IA gera um registro `AiSuggestion` no banco, com payload estruturado
  validado, provedor e modelo.
- **Nada é aplicado automaticamente**: categoria e prioridade só mudam quando um
  atendente clica em "Aceitar". A resposta sugerida apenas preenche o editor, e o
  atendente ainda envia a mensagem.
- Classificação e urgência são geradas de forma **assíncrona após o commit** da
  criação do chamado, para não bloquear a abertura.
- O provedor é abstraído (`AiProvider`): `mock` determinístico para demo/testes e
  `openai` para qualquer endpoint compatível com a API de chat da OpenAI.
- Falhas de IA degradam com elegância: heurística por palavras-chave para
  classificação/urgência; erro 503 amigável para resposta/resumo.
- A taxa de aceite das sugestões aparece nos indicadores.

## Alternativas consideradas

- **Aplicar automaticamente**: mais "mágico", porém arriscado e difícil de demonstrar
  responsabilidade. Descartado.
- **Só IA síncrona na criação**: introduz latência de até 8s+ na abertura do chamado.

## Consequências

- O atendente tem controle total e o histórico registra quem aceitou/descartou.
- A demo funciona sem chave de API (provedor `mock`).
- Prompts ficam versionados em `backend/src/main/resources/prompts/`.
