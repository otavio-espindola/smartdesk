package com.smartdesk.ai;

public interface AiProvider {

    String name();

    String chat(String systemPrompt, String userPrompt);
}
