package loop.dashboard;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;
import loop.admin.AdminService;
import loop.catalog.CatalogService;
import loop.circle.CircleService;
import loop.circle.ExpiryService;
import loop.common.CurrentUserService;
import loop.credit.CreditService;
import loop.matching.MatchingService;
import loop.offer.OfferService;
import loop.profile.ProfileService;
import loop.review.ReviewService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 【组员一·系统集成】聚合各业务模块的数据，为 /data 提供一次请求所需的全部视图数据。
 *
 * <p>该接口体现模块之间的集成关系：组员二提供个人信息与需求，组员一提供匹配，
 * 组员三提供技能环、教学、信用、评价及后台管理数据。字段名与原前端约定保持完全一致。</p>
 */
@Service
public class DashboardService {

    private final CurrentUserService currentUserService;
    private final ExpiryService expiryService;
    private final CatalogService catalogService;
    private final OfferService offerService;
    private final MatchingService matchingService;
    private final ProfileService profileService;
    private final CircleService circleService;
    private final CreditService creditService;
    private final ReviewService reviewService;
    private final AdminService adminService;

    public DashboardService(
            CurrentUserService currentUserService,
            ExpiryService expiryService,
            CatalogService catalogService,
            OfferService offerService,
            MatchingService matchingService,
            ProfileService profileService,
            CircleService circleService,
            CreditService creditService,
            ReviewService reviewService,
            AdminService adminService) {
        this.currentUserService = currentUserService;
        this.expiryService = expiryService;
        this.catalogService = catalogService;
        this.offerService = offerService;
        this.matchingService = matchingService;
        this.profileService = profileService;
        this.circleService = circleService;
        this.creditService = creditService;
        this.reviewService = reviewService;
        this.adminService = adminService;
    }

    /**
     * 打开页面/刷新数据时调用。事务不仅为了读：开头 expire() 会更新超时状态并释放需求。
     */
    @Transactional
    public Map<String, Object> load(Principal principal) {
        // 【组员一·答辩 4/6】先处理失效邀请，再查可用需求。否则已经过期的邀请可能还占着小王的需求。
        // 为什么读取也开事务？加载页面可能先把过期邀请标成已超时并释放需求，所以这一步也可能写数据库。
        expiryService.expire();
        int userId = currentUserService.requireUserId(principal);
        boolean admin = currentUserService.isAdmin(userId);
        // Map 可以理解为按名字查值的字典。键是字符串，值可能是数字、布尔值或列表，所以统一声明成 Object。
        // 现场追踪：下面的 matches 对应浏览器里的 d.matches。若推荐为空，先看 /data 的响应，再查 MatchingService.match。
        Map<String, Object> data = new HashMap<>();
        // 【组员二】当前用户、管理员标记、发布/筛选用的分类（Redis 缓存）、可用需求、个人资料。
        data.put("me", userId);
        data.put("admin", admin);
        data.put("skills", catalogService.list());
        data.put("offers", offerService.available());
        data.put("people", profileService.people());
        // 【组员一】停在下面这一行。右边 match(userId) 计算组合，左边 matches 对应 matching.js 的 d.matches。
        // 点进 match 看算法。返回这里后，再看末尾 if (admin) 怎样限制统计和举报数据的返回范围。
        data.put("matches", matchingService.match(userId));
        // 【组员三】技能环、教学任务、信用流水、评价及管理员专属的统计和举报。
        data.put("rings", circleService.ringsFor(userId));
        data.put("tasks", circleService.tasksFor(userId));
        data.put("history", creditService.history(userId, admin));
        data.put("reviews", reviewService.reviews());
        // 普通用户的响应里不放举报列表。浏览器隐藏管理按钮只影响显示，返回哪些数据由这里决定。
        if (admin) {
            data.put("count", adminService.countCircles());
            data.put("reports", adminService.reports());
        }
        return data;
    }
}
