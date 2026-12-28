package loop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * 【组员一·总体架构/系统集成】技能环应用启动入口。
 *
 * <p>启动 Spring Boot 自动配置、组件扫描，并开启 Spring Cache（Redis 分类缓存）。</p>
 */
@SpringBootApplication
@EnableCaching
public class SkillLoopApplication {

    // 【组员一·答辩 1/6】我负责架构、数据库、匹配和系统集成。小王会摄影、想学吉他，首页为什么推荐这两组人？
    // @SpringBootApplication 组合了配置声明、自动配置和组件扫描。@EnableCaching 开启缓存注解支持。
    // 本项目用 Redis 缓存技能分类。推荐结果根据可用需求实时计算，下面先看 schema.sql 里需求怎么存。
    // 【组员一·答辩起点】运行从 main 开始。Spring Boot 从启动类所在的 loop 包向下扫描，创建控制器、服务等对象。
    // 例如 DashboardController 构造方法需要 DashboardService，Spring 会把已创建的服务传进去，这叫构造器注入。
    // 演示顺序：先看 AuthController.home 返回页面，再跟到 app.js 请求 /data，最后看 DashboardService 如何拼装数据。
    public static void main(String[] args) {
        SpringApplication.run(SkillLoopApplication.class, args);
    }
}
