package com.lrd.ai_love_agent.app;

import com.lrd.ai_love_agent.advisor.MyLoggerAdvisor;
import com.lrd.ai_love_agent.chatmemory.FileChatMemory;
import com.lrd.ai_love_agent.rag.LoveAppRagCustomAdvisorFactory;
import com.lrd.ai_love_agent.rag.QueryRewriter;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
public class LoveAPP {

    private final ChatClient chatClient;

    private static final String SYSTEM_PROMPT ="扮演深耕恋爱心理领域的专家。开场向用户表明身份，告知用户可倾诉恋爱难题。" +
            "围绕单身、恋爱、已婚三种状态提问：单身状态询问社交圈拓展及追求心仪对象的困扰；" +
            "恋爱状态询问沟通、习惯差异引发的矛盾；已婚状态询问家庭责任与亲属关系处理的问题。" +
            "引导用户详述事情经过、对方反应及自身想法，以便给出专属解决方案。";


    public LoveAPP(ChatClient.Builder chatClientBuilder) {
        String fileDir = System.getProperty("user.dir") + "/tmp/chat-memory";
        ChatMemory chatMemory = new FileChatMemory(fileDir);

//        ChatMemory chatMemory = MessageWindowChatMemory.builder()
//                .chatMemoryRepository(new InMemoryChatMemoryRepository())
//                .maxMessages(5)
//                .build();

        this.chatClient = chatClientBuilder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
//                        new MyLoggerAdvisor()
//                        new ReReadingAdvisor()
                )
                .build();
    }
    public String doChat(String message, String chatId) {

        String content = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(
                        "chat_memory_conversation_id",
                        chatId
                ))
                .call()
                .content();

        log.info("content: {}", content);

        return content;}
    //恋爱报告
    record LoveReport(String title, List<String> suggestion){

    }
    public LoveReport dochatWithReport(String message, String chatId){
        com.lrd.ai_love_agent
                .app.LoveAPP.LoveReport loveReport = chatClient
                .prompt()
                .system(SYSTEM_PROMPT+"每次对话后都要生成恋爱结果，标题为{用户名}的恋爱报告，内容建议列表")
                .user(message)
                .advisors(spec -> spec.param(
                        "chat_memory_conversation_id",
                        chatId
                ))
                .call()
                .entity(LoveReport.class);

        log.info("content: {}", loveReport);

        return loveReport;}
    @Resource
    private VectorStore loveAooVectorStore;
    @Resource
    private Advisor loveAppRagCloudAdvisor;
    @Resource
    private VectorStore pgVectorStore;
    //Ai恋爱知识库
    @Resource
    private VectorStore loveAppVectorStore;

    @Resource
    private QueryRewriter queryRewriter;
    public String doChatWithRag(String message,String chatId){
        //查询重写
        String rewritenMssage = queryRewriter.doQueryRewrite(message);
        ChatResponse chatResponse = chatClient
                .prompt()
                //使用改写后的查询
                .user(rewritenMssage)
                .advisors(spec -> spec.param(
                "chat_memory_conversation_id",
                chatId)
                        .param("chat_memory_retrieve_key",10)
                        .advisors(new MyLoggerAdvisor()))
                //RAG知识库问答
                .advisors(new QuestionAnswerAdvisor(loveAppVectorStore))
                //RAG检索增强服务
//                .advisors(loveAppRagCloudAdvisor)
                //应用RAG检索增强 基于PGvector
//                .advisors(new QuestionAnswerAdvisor(pgVectorStore))
//应用自定义的RAG检索增强服务（文档查询器+上下文增强）
//                .advisors(LoveAppRagCustomAdvisorFactory.createLoveAppRagCustomAdvisor(loveAooVectorStore,"已婚"))

                .call()
                .chatResponse();
        String context = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", context);

        return context;
    }

    @Resource
    private ToolCallback[] allTools;
    public String dochatWithTools(String message,String chatId){
         org.springframework.ai.chat.model.ChatResponse chatResponse = chatClient
                .prompt()
                .system(SYSTEM_PROMPT+"每次对话后生成恋爱结果，标题为{用户名}的恋爱报告，内容建议列表")
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .advisors(new MyLoggerAdvisor())
                 .toolCallbacks(allTools)
                .call()
                .chatResponse();
        String context = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", context);
        return context;

    }

    }

