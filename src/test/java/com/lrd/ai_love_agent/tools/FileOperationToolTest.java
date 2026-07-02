package com.lrd.ai_love_agent.tools;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.stringtemplate.v4.ST;

import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
class FileOperationToolTest {

    @Test
    void readFile() {
        FileOperationTool fileOperationTool = new FileOperationTool();
        String filename = "恋爱攻略.txt";
        String result = fileOperationTool.readFile(filename);
        Assertions.assertNotNull(result);
    }

    @Test
    void writeFile() {
        FileOperationTool fileOperationTool = new FileOperationTool();
        String filename = "恋爱攻略.txt";
        String filecontext = "恋爱666";
        String result = fileOperationTool.writeFile(filename,filecontext);
        Assertions.assertNotNull(result);
    }
}