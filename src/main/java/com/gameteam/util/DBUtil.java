package com.gameteam.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * JDBC 连接池工具（HikariCP）。
 * 优先读取环境变量 DB_URL / DB_USER / DB_PWD，其次读取 classpath:db.properties。
 * 连接池在首次取连接时惰性初始化（数据库不可用不影响应用启动，/health 可正常上报 degraded）；
 * 应用停止 / 卸载时由 AppLifecycleListener 调用 {@link #close()} 释放连接池。
 */
public final class DBUtil {

    private static final String URL;
    private static final String USER;
    private static final String PWD;
    private static final int POOL_MAX;
    private static final int POOL_MIN_IDLE;
    private static final long POOL_TIMEOUT_MS;

    private static volatile HikariDataSource dataSource;

    static {
        Properties props = new Properties();
        try (InputStream in = DBUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (Exception ignore) {
            // 读取失败时使用下面的默认值
        }

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("未找到 MySQL 驱动：" + e.getMessage());
        }

        URL = env("DB_URL", props.getProperty("db.url",
                "jdbc:mysql://localhost:3306/game_team?useUnicode=true&characterEncoding=utf8"
                        + "&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"));
        USER = env("DB_USER", props.getProperty("db.user", "root"));
        PWD = env("DB_PWD", props.getProperty("db.password", ""));

        // 连接池参数（可用环境变量覆盖）：最大连接数默认 10、最小空闲默认 2、取连接超时默认 10 秒
        POOL_MAX = intEnv("DB_POOL_MAX", 10);
        POOL_MIN_IDLE = intEnv("DB_POOL_MIN_IDLE", 2);
        POOL_TIMEOUT_MS = longEnv("DB_POOL_TIMEOUT_MS", 10_000L);
    }

    private DBUtil() {
    }

    private static String env(String key, String def) {
        String v = System.getenv(key);
        return (v == null || v.isEmpty()) ? def : v;
    }

    private static int intEnv(String key, int def) {
        try {
            String v = System.getenv(key);
            return (v == null || v.isEmpty()) ? def : Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static long longEnv(String key, long def) {
        try {
            String v = System.getenv(key);
            return (v == null || v.isEmpty()) ? def : Long.parseLong(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** 从连接池借出连接（try-with-resources 关闭即为归还连接池）。 */
    public static Connection getConnection() throws SQLException {
        try {
            return getDataSource().getConnection();
        } catch (RuntimeException e) {
            // 连接池初始化失败（如数据库不可用）属于运行期异常，包装为 SQLException 保持调用方约定
            throw new SQLException("获取数据库连接失败：" + e.getMessage(), e);
        }
    }

    private static HikariDataSource getDataSource() {
        HikariDataSource ds = dataSource;
        if (ds == null) {
            synchronized (DBUtil.class) {
                ds = dataSource;
                if (ds == null) {
                    ds = createDataSource();
                    dataSource = ds;
                }
            }
        }
        return ds;
    }

    private static HikariDataSource createDataSource() {
        HikariConfig config = new HikariConfig();
        config.setPoolName("game-team-pool");
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setJdbcUrl(URL);
        config.setUsername(USER);
        config.setPassword(PWD);
        config.setMaximumPoolSize(POOL_MAX);
        config.setMinimumIdle(POOL_MIN_IDLE);
        config.setConnectionTimeout(POOL_TIMEOUT_MS);
        return new HikariDataSource(config);
    }

    /** 关闭连接池（Web 应用卸载 / 进程退出时调用）。 */
    public static void close() {
        HikariDataSource ds = dataSource;
        if (ds != null) {
            synchronized (DBUtil.class) {
                ds = dataSource;
                dataSource = null;
                if (ds != null) {
                    ds.close();
                }
            }
        }
    }
}
