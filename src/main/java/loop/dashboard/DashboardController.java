package loop.dashboard;

import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 【组员一·系统集成】前端统一数据入口 GET /data。
 */
@RestController
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    // 【组员一·答辩 3/6】浏览器拿到 Thymeleaf 渲染的页面后，core.js 的 refresh() 再发 GET /data。
    // Spring 通过上面的构造方法注入 DashboardService。控制器接收请求，具体数据由 load() 组装。
    // Principal 来自当前登录会话。后端据此确定给谁推荐，浏览器无需传入用户编号。
    // 追问：为什么这里能返回 JSON？@RestController 让方法结果直接写进响应体，Spring 用消息转换器把 Map 转成 JSON。
    // 对照 AuthController 的 @Controller，那里返回的 index 是模板名。浏览器拿到页面后才另发这次数据请求。
    @GetMapping("/data")
    public Map<String, Object> data(Principal principal) {
        return dashboardService.load(principal);
    }
}
