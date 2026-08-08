package com.zja.util;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

/**
 * Initializes the connection pool with the web application and closes it on shutdown.
 */
@WebListener
public class DataSourceContextListener implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        DataSourceUtil.initialize();
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        DataSourceUtil.close();
    }
}
