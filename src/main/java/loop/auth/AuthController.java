package loop.auth;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 【组员二·用户注册登录】登录/注册页面与注册提交的后端入口。
 */
@Controller
public class AuthController {

    private final RegistrationService registrationService;

    public AuthController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    /** GET /login：显示 Thymeleaf 登录/注册模板。 */
    // 【组员二·答辩起点】先区分请求方式。GET /login 打开页面，POST /login 由 Spring Security 拦截处理，POST /join 才进下面的注册方法。
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    /** GET /：登录后进入主页面外壳，后续由 /js/app.js 请求 /data 渲染。 */
    @GetMapping("/")
    public String home() {
        return "index";
    }

    /**
     * POST /join：登录页“注册新账号”按钮提交到这里。
     * 使用 PRG 模式重定向，让登录页通过 ?joined / ?invalid 显示提示。
     */
    @PostMapping("/join")
    public String register(
            @RequestParam("username") String username,
            @RequestParam("password") String password) {
        // redirect 让浏览器重新发 GET 请求。login.html 根据地址里的 joined 或 invalid 显示提示，注册成功后还需要登录。
        return registrationService.register(username, password)
                ? "redirect:/login?joined"
                : "redirect:/login?invalid";
    }
}
