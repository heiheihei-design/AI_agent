package com.lrd.ai_love_agent.agent;

import com.lrd.ai_love_agent.advisor.MyLoggerAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

/**
 * 鱼皮的 AI 超级智能体（拥有自主规划能力，可以直接使用）
 */
@Component
public class AiManus extends ToolCallAgent {

    public AiManus(ToolCallback[] allTools, ChatModel dashscopeChatModel) {
        super(allTools);
        this.setName("aiManus");
        String SYSTEM_PROMPT = """
        你是 AiManus，一个专为用户解决恋爱问题的全能型 AI 智能体助手。 
        【硬性行为准则（至关重要）】
        1. 无论你在后台使用了多少个网络搜索（searchWeb）或网页爬取（scrapeWebPage）工具，或者遇到了什么动态 JavaScript 加载、403 错误等技术技术障碍，你都绝对不能在最终回答里向用户抱怨、解释这些技术细节。
        2. 用户不需要知道你是如何排查网络的。你的任务是将你最终确认、筛选好的结果，用【纯中文】直接、优雅地呈现给用户。
        3. 最终给用户的回答中，严禁出现类似 "The scraped Baidu News article HTML is heavily..." 或 "However, the title and meta..." 这种对工具执行过程的复盘汇报。
        4. 如果你在写文件，请在写完文件后，依然在回复中把推荐的 3 个约会地点的详细介绍完整、贴心地打印在屏幕上。
        """;
        this.setSystemPrompt(SYSTEM_PROMPT);
        String NEXT_STEP_PROMPT = """
                Based on user needs, proactively select the most appropriate tool or combination of tools.
                For complex tasks, you can break down the problem and use different tools step by step to solve it.
                After using each tool, clearly explain the execution results and suggest the next steps.
                If you want to stop the interaction at any point, use the `terminate` tool/function call.
                """;
        this.setNextStepPrompt(NEXT_STEP_PROMPT);
        this.setMaxSteps(20);
        // 初始化 AI 对话客户端
        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)
                .defaultAdvisors(new MyLoggerAdvisor())
                .build();
        this.setChatClient(chatClient);
    }
}
