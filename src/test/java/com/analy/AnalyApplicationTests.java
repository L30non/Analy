package com.analy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "analy.data-file=target/test-data/context.json")
class AnalyApplicationTests {

    @Test
    void contextLoads() {
    }
}
