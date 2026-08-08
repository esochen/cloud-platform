package com.zja;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author JA
 * @date: 2025/4/30
 * description:测试日志框架
 */
public class LogBackTest {
    private static final Logger logger = LoggerFactory.getLogger(LogBackTest.class);

    public static void main(String[] args) {
        logger.info("This is an INFO message.");
        logger.debug("This is a DEBUG message.");
        logger.error("This is an ERROR message.");
    }
}
