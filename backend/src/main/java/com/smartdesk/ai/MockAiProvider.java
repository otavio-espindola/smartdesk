package com.smartdesk.ai;

import java.util.Locale;

/**
 * Provedor determinístico usado na demo offline e nos testes.
 * Simula as saídas estruturadas esperadas de cada tarefa de IA.
 */
public class MockAiProvider implements AiProvider {

    @Override
    public String name() {
        return "mock";
    }

    @Override
    public String chat(String systemPrompt, String userPrompt) {
        String text = (userPrompt == null ? "" : userPrompt).toLowerCase(Locale.ROOT);

        if (systemPrompt.contains("TASK=CLASSIFY")) {
            return """
                    {"categoryName":"%s","confidence":0.78,"rationale":"Análise semântica simulada do texto do chamado (provedor mock)."}
                    """.formatted(categoryFor(text)).trim();
        }

        if (systemPrompt.contains("TASK=PRIORITY")) {
            return """
                    {"priority":"%s","confidence":0.74,"rationale":"Estimativa baseada em impacto e bloqueio descritos no chamado (provedor mock).","signals":["texto do chamado","palavras de impacto"]}
                    """.formatted(priorityFor(text)).trim();
        }

        if (systemPrompt.contains("TASK=REPLY")) {
            return """
                    {"body":"Olá! Obrigado por abrir o chamado. Analisei a sua solicitação e já estou verificando o que pode estar acontecendo. Enquanto isso, você pode me enviar um print do erro ou o horário aproximado em que o problema começou? Assim consigo te ajudar mais rápido."}
                    """.trim();
        }

        if (systemPrompt.contains("TASK=SUMMARY")) {
            return """
                    {"summary":"O cliente relatou o problema descrito no chamado e o atendimento está em andamento.","keyPoints":["Relato inicial do cliente","Atendimento em andamento"],"currentState":"Em análise pela equipe","nextStep":"Confirmar detalhes e reproduzir o problema"}
                    """.trim();
        }

        return "{}";
    }

    private String categoryFor(String text) {
        if (containsAny(text, "senha", "login", "acesso", "conta", "autentic")) {
            return "Conta e Acesso";
        }
        if (containsAny(text, "cobrança", "cobranca", "pagamento", "fatura", "plano")) {
            return "Cobrança";
        }
        if (containsAny(text, "integração", "integracao", "api", "webhook")) {
            return "Integração";
        }
        if (containsAny(text, "rede", "conexão", "conexao", "vpn", "dns", "lentidão", "lentidao")) {
            return "Rede e Conectividade";
        }
        if (containsAny(text, "equipamento", "impressora", "notebook", "monitor", "hardware")) {
            return "Hardware";
        }
        if (containsAny(text, "documentação", "documentacao", "manual", "guia")) {
            return "Documentação";
        }
        if (containsAny(text, "erro", "bug", "sistema", "travando", "indisponível", "indisponivel")) {
            return "Sistema";
        }
        return "Suporte Geral";
    }

    private String priorityFor(String text) {
        if (containsAny(text, "parado", "produção", "producao", "urgente", "crítico", "critico",
                "todos os usuários", "todos os usuarios", "perda de dados")) {
            return "CRITICA";
        }
        if (containsAny(text, "não consigo", "nao consigo", "erro", "bloqueado", "falha")) {
            return "ALTA";
        }
        if (containsAny(text, "dúvida", "duvida", "como faço", "como faco", "sugestão", "sugestao")) {
            return "BAIXA";
        }
        return "MEDIA";
    }

    private boolean containsAny(String text, String... terms) {
        for (String term : terms) {
            if (text.contains(term)) {
                return true;
            }
        }
        return false;
    }
}
