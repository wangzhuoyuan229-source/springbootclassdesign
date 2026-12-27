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

    // 追问：为什么这里能返回 JSON？@RestController 让方法结果直接写进响应体，Spring 用消息转换器把 Map 转成 JSON。
    // 对照 AuthController 的 @Controller，那里返回的 index 是模板名。浏览器拿到页面后才另发这次数据请求。
    @GetMapping("/data")
    public Map<String, Object> data(Principal principal) {
        return dashboardService.load(principal);
    }
}
