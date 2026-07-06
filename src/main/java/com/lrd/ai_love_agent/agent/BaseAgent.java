package com.lrd.ai_love_agent.agent;

import cn.hutool.core.util.StrUtil;
import com.lrd.ai_love_agent.agent.model.AgentState;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 抽象基础代理类，用于管理代理状态和执行流程。
 * <p>
 * 提供状态转换、内存管理和基于步骤的执行循环的基础功能。
 * 子类必须实现step方法。
 */
@Data
@Slf4j
public abstract class BaseAgent {

    // 核心属性
    private String name;

    // 提示词
    private String systemPrompt;
    private String nextStepPrompt;

    // 代理状态
    private AgentState state = AgentState.IDLE;

    // 执行步骤控制
    private int currentStep = 0;
    private int maxSteps = 10;

    // LLM 大模型
    private ChatClient chatClient;

    // Memory 记忆（需要自主维护会话上下文）
    private List<Message> messageList = new ArrayList<>();

    /**
     * 运行代理
     *
     * @param userPrompt 用户提示词
     * @return 执行结果
     */
    private String finalOutput = "";
    public String run(String userPrompt) {
        if (this.state != AgentState.IDLE) {
            throw new RuntimeException("Cannot run agent from state: " + this.state);
        }
        if (StrUtil.isBlank(userPrompt)) {
            throw new RuntimeException("Cannot run agent with empty user prompt");
        }

        this.state = AgentState.RUNNING;
        messageList.add(new UserMessage(userPrompt));

        try {
            for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {
                currentStep = i + 1;
                log.info("Executing step {}/{}", currentStep, maxSteps);

                // 执行单步（这里面会更新 finalOutput）
                String stepResult = step();
            }

            if (currentStep >= maxSteps) {
                state = AgentState.FINISHED;
            }

            // 【核心修改】网页最终拿到的就是这个 finalOutput
            return this.finalOutput;

        } catch (Exception e) {
            state = AgentState.ERROR;
            log.error("Error executing agent", e);
            return "报歉，处理您的请求时出现错误：" + e.getMessage();
        } finally {
            this.cleanup();
        }
    }

    /**
     * 运行代理（流式输出）
     *
     * @param userPrompt 用户提示词
     * @return 执行结果
     */
    public SseEmitter runStream(String userPrompt) {
        SseEmitter sseEmitter = new SseEmitter(300000L);

        CompletableFuture.runAsync(() -> {
            try {
                if (this.state != AgentState.IDLE) {
                    sseEmitter.send(SseEmitter.event().name("error").data("无法运行智能体"));
                    sseEmitter.complete();
                    return;
                }
            } catch (Exception e) {
                sseEmitter.completeWithError(e);
                return;
            }

            this.state = AgentState.RUNNING;
            this.messageList.add(new UserMessage(userPrompt));

            try {
                // 1. 业务逻辑在后台静默循环，think()里如果发现有工具要调用，会直接过滤掉噪声Text
                for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {
                    this.currentStep = i + 1;
                    this.step(); // 内部触动 think() -> act()
                }

                if (currentStep >= maxSteps && state != AgentState.FINISHED) {
                    this.state = AgentState.FINISHED;
                }

                // 2. 此时只有当 toolCallList.isEmpty() 被触发，状态真正变为 FINISHED，
                // 且 finalOutput 拿到了模型最终干干净净的中文总结时，才向前台网页派发
                if (this.state == AgentState.FINISHED) {
                    String cleanResult = this.getFinalOutput();

                    if (StrUtil.isNotBlank(cleanResult)) {
                        int chunkSize = 3;
                        for (int i = 0; i < cleanResult.length(); i += chunkSize) {
                            String chunk = cleanResult.substring(i, Math.min(i + chunkSize, cleanResult.length()));
                            sseEmitter.send(SseEmitter.event().name("message").data(chunk));
                            Thread.sleep(10);
                        }
                    } else {
                        sseEmitter.send(SseEmitter.event().name("message").data("为您找到了合适的推荐结果，但未提取到纯文本。"));
                    }
                }
                sseEmitter.complete();
            } catch (Exception e) {
                this.state = AgentState.ERROR;
                try {
                    sseEmitter.send(SseEmitter.event().name("error").data("错误：" + e.getMessage()));
                    sseEmitter.complete();
                } catch (IOException ex) {
                    sseEmitter.completeWithError(ex);
                }
            }
        });
        return sseEmitter;
    }

    /**
     * 定义单个步骤
     *
     * @return
     */
    public abstract String step();

    /**
     * 清理资源
     */
    protected void cleanup() {
        // 子类可以重写此方法来清理资源
    }
}
