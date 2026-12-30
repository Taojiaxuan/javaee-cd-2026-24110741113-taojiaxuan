package com.gameteam.web;

import com.gameteam.util.DBUtil;
import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;

/**
 * 应用生命周期监听：Web 应用停止 / 卸载时按顺序释放数据库相关资源，
 * 避免 Tomcat 重部署时连接、线程与驱动泄漏（日志出现 "webapp 未能停止线程 / 未能注销 JDBC 驱动" 警告）：
 * 1) 关闭 HikariCP 连接池（停止 housekeeper 线程并关闭连接）；
 * 2) 停止 MySQL 驱动内置的 AbandonedConnectionCleanupThread；
 * 3) 注销本 Web 应用类加载器注册的 JDBC 驱动。
 */
@WebListener
public class AppLifecycleListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        // 连接池为惰性初始化（首次取连接时创建），此处无需启动动作
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        // 1) 关闭连接池
        DBUtil.close();

        // 2) 停止 MySQL 驱动的清理线程
        try {
            AbandonedConnectionCleanupThread.checkedShutdown();
        } catch (Exception ignore) {
            // 驱动未加载或已停止时忽略
        }

        // 3) 注销本应用类加载器注册的 JDBC 驱动
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            if (driver.getClass().getClassLoader() == getClass().getClassLoader()) {
                try {
                    DriverManager.deregisterDriver(driver);
                } catch (SQLException ignore) {
                    // 注销失败时交由 Tomcat 的兜底清理处理
                }
            }
        }
    }
}
