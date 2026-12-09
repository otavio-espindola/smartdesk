INSERT INTO categories (id, name, description) VALUES
    ('a0000000-0000-0000-0000-000000000001', 'Conta e Acesso', 'Login, senha, permissões e cadastro'),
    ('a0000000-0000-0000-0000-000000000002', 'Cobrança', 'Faturas, pagamentos e planos'),
    ('a0000000-0000-0000-0000-000000000003', 'Sistema', 'Erros, indisponibilidade e comportamento inesperado'),
    ('a0000000-0000-0000-0000-000000000004', 'Integração', 'APIs, webhooks e sistemas externos'),
    ('a0000000-0000-0000-0000-000000000005', 'Rede e Conectividade', 'Conexão, VPN, DNS e lentidão de rede'),
    ('a0000000-0000-0000-0000-000000000006', 'Hardware', 'Equipamentos, periféricos e infraestrutura'),
    ('a0000000-0000-0000-0000-000000000007', 'Documentação', 'Dúvidas sobre manuais, guias e processos'),
    ('a0000000-0000-0000-0000-000000000008', 'Suporte Geral', 'Solicitações que não se encaixam nas demais categorias');

INSERT INTO sla_policies (id, priority, resolution_hours) VALUES
    ('b0000000-0000-0000-0000-000000000001', 'CRITICA', 4),
    ('b0000000-0000-0000-0000-000000000002', 'ALTA', 8),
    ('b0000000-0000-0000-0000-000000000003', 'MEDIA', 24),
    ('b0000000-0000-0000-0000-000000000004', 'BAIXA', 72);
