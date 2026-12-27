package loop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * 【组员二·用户注册登录】Spring Security 会话认证配置。
 *
 * <p>只放行登录、注册、样式表和错误页；其余请求都必须登录。登录表单 POST /login
 * 由 Spring Security 的过滤器处理，不需要再写一个登录控制器。CSRF 使用默认开启配置。</p>
 */
@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        // 注册时 encode 生成带随机盐的哈希。登录时框架用 matches 验证输入，同一密码两次编码的字符串通常也不同。
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // 规则按顺序匹配。登录前也要能访问注册入口和登录页样式，其余请求要求已经登录。
                // 追问：登录就能管理用户吗？authenticated 只检查登录，AdminService 还会核实管理员身份。
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/join", "/login", "/style.css", "/skill-loop.png", "/error").permitAll()
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/", true))
                .build();
    }
}
