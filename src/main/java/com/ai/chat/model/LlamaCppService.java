package com.ai.chat.model;

import de.kherud.llama.InferenceParameters;
import de.kherud.llama.LlamaModel;
import de.kherud.llama.ModelParameters;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service("llama-cpp")
public class LlamaCppService implements AiChatService {

    private final LlamaModel llamaModel;
    private final ChatModel chatModel;
    private final double temperature;
    private final int maxTokens;

    private class LocalLlamaChatModel implements ChatModel {
        @Override
        public ChatResponse doChat(ChatRequest request) {
            String prompt = buildPrompt(request.messages());
            String output = generateText(prompt);
            return ChatResponse.builder()
                    .aiMessage(AiMessage.from(output))
                    .build();
        }

        // 用于Qwen_Qwen3.5-9B-GGUF/Qwen_Qwen3.5-9B-Q6_K_L.gguf
//    private String generateText(String prompt) {
//        InferenceParameters inferParams = new InferenceParameters(prompt)
//                .setTemperature((float) temperature)
//                .setNPredict(maxTokens)
//                .setStopStrings("<|im_end|>", "<|im_start|>");
//        return llamaModel.complete(inferParams);
//    }

        // 用于Qwen_Qwen3.5-9B-GGUF/Qwen_Qwen3.5-9B-Q6_K_L.gguf
//        private String buildPrompt(List<ChatMessage> messages) {
//            StringBuilder sb = new StringBuilder();
//            for (ChatMessage msg : messages) {
//                if (msg instanceof SystemMessage sm) {
//                    sb.append("<|im_start|>system\n").append(sm.text()).append("<|im_end|>\n");
//                } else if (msg instanceof UserMessage um) {
//                    sb.append("<|im_start|>user\n").append(um.singleText()).append("<|im_end|>\n");
//                } else if (msg instanceof AiMessage am && am.text() != null) {
//                    sb.append("<|im_start|>assistant\n").append(am.text()).append("<|im_end|>\n");
//                }
//            }
//            sb.append("<|im_start|>assistant\n");
//            return sb.toString();
//        }

        // 用于Llama-3.1-8B-Instruct-Q4_K_M.gguf
        private String generateText(String prompt) {
            InferenceParameters inferParams = new InferenceParameters(prompt)
                    .setTemperature((float) temperature)
                    .setNPredict(maxTokens)
                    // Llama 3 的核心结束标记是 <|eot_id|>，同时保留 <|end_of_text|> 兜底
                    .setStopStrings("<|eot_id|>", "<|end_of_text|>");
            return llamaModel.complete(inferParams);
        }

        // 用于 meta-llama-3.1-8b-instruct-q4_k_m.gguf
        private String buildPrompt(List<ChatMessage> messages) {
            StringBuilder sb = new StringBuilder();
            sb.append("<|begin_of_text|>");
            for (ChatMessage msg : messages) {
                if (msg instanceof SystemMessage sm) {
                    sb.append("<|start_header_id|>system<|end_header_id|>\n\n")
                            .append(sm.text())
                            .append("<|eot_id|>");
                } else if (msg instanceof UserMessage um) {
                    sb.append("<|start_header_id|>user<|end_header_id|>\n\n")
                            .append(um.singleText())
                            .append("<|eot_id|>");
                } else if (msg instanceof AiMessage am && am.text() != null) {
                    sb.append("<|start_header_id|>assistant<|end_header_id|>\n\n")
                            .append(am.text())
                            .append("<|eot_id|>");
                }
            }
            sb.append("<|start_header_id|>assistant<|end_header_id|>\n\n");
            return sb.toString();
        }
    }

    public LlamaCppService(
            @Value("${langchain4j.llama-cpp.model-path}") String modelPath,
            @Value("${langchain4j.llama-cpp.context-size:4096}") int contextSize,
            @Value("${langchain4j.llama-cpp.gpu-layers:0}") int gpuLayers,
            @Value("${langchain4j.llama-cpp.threads:4}") int threads,
            @Value("${langchain4j.llama-cpp.temperature:0.3}") double temperature,
            @Value("${langchain4j.llama-cpp.max-tokens:2048}") int maxTokens) {

        this.temperature = temperature;
        this.maxTokens = maxTokens;

        ModelParameters modelParams = new ModelParameters()
                .setModel(modelPath)
                .setCtxSize(contextSize)
                .setGpuLayers(gpuLayers)
                .setThreads(threads);

        this.llamaModel = new LlamaModel(modelParams);
        this.chatModel = new LocalLlamaChatModel();
    }

    @Override
    public String chat(String userMessage) {
        return chatModel.chat(userMessage);
    }

    @Override
    public String chatWithSystem(String systemPrompt, String userMessage) {
        ChatResponse response = chatModel.chat(
                SystemMessage.from(systemPrompt),
                UserMessage.from(userMessage)
        );
        return response.aiMessage().text();
    }

    @Override
    public ChatModel getChatModel() {
        return chatModel;
    }

    @PreDestroy
    public void destroy() {
        if (llamaModel != null) {
            llamaModel.close();
        }
    }

}
