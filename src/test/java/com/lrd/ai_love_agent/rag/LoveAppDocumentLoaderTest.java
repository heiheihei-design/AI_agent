package com.lrd.ai_love_agent.rag;

import com.lrd.ai_love_agent.rag.LoveAppDocumentLoader;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
class LoveAppDocumentLoaderTest {
    @Resource
    private LoveAppDocumentLoader loveAppDocumentLoader;
    @Test
    void loadMarkDowns(){
        loveAppDocumentLoader.loadMarkdowns();
    }

}