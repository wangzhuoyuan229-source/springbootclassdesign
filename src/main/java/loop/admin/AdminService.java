package loop.admin;

import java.util.List;
import loop.catalog.CatalogService;
import loop.circle.ExpiryService;
import loop.common.Checks;
import loop.common.CurrentUserService;
import loop.credit.CreditService;
import loop.persistence.Complaint;
import loop.persistence.ComplaintRepository;
import loop.persistence.CircleRepository;
import loop.persistence.Person;
import loop.persistence.PersonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 【组员三·后台管理/信用评分】管理员维护分类、启停账号、审核举报，全部通过 Spring Data JPA 完成。
 *
 * <p>所有方法都接收操作人 actorId，并在服务层用数据库中的 admin 标记重新鉴权，
 * 即使绕过后台导航也需通过权限检查。</p>
 */
@Service
@Transactional
public class AdminService {

    private final PersonRepository people;
    private final ComplaintRepository complaints;
    private final CircleRepository circles;
    private final CurrentUserService currentUserService;
    private final ExpiryService expiryService;
    private final CatalogService catalogService;
    private final CreditService creditService;

    public AdminService(
            PersonRepository people,
            ComplaintRepository complaints,
            CircleRepository circles,
            CurrentUserService currentUserService,
            ExpiryService expiryService,
            CatalogService catalogService,
            CreditService creditService) {
        this.people = people;
        this.complaints = complaints;
        this.circles = circles;
        this.currentUserService = currentUserService;
        this.expiryService = expiryService;
        this.catalogService = catalogService;
        this.creditService = creditService;
    }

    /**
     * 新增/修改技能分类：仅管理员，名称去首尾空白后非空且不超过 32 字。
     * CatalogService.save 使用 JPA 保存并清空 Redis 的 catalog 缓存。
     */
    public void saveCategory(int actorId, int categoryId, String body) {
        expiryService.expire();
        String title = cleanBody(body);
        Checks.require(currentUserService.isAdmin(actorId)
                && !title.isBlank()
                && title.length() <= 32);
        catalogService.save(categoryId, title);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteCategory(int actorId, int categoryId) {
        Checks.require(currentUserService.isAdmin(actorId));
        catalogService.delete(categoryId);
    }

    /** 管理员启用/停用普通用户；不能操作自己，也不能停用其他管理员。 */
    public void toggleAccount(int actorId, int targetUserId) {
        expiryService.expire();
        Checks.require(currentUserService.isAdmin(actorId) && targetUserId != actorId);
        Person target = people.findById(targetUserId).orElseThrow(IllegalArgumentException::new);
        Checks.require(Integer.valueOf(0).equals(target.getAdmin()));
        // active 取 0 或 1，1 减去原值就能切换启停。前面先验证操作者是管理员，且目标是其他普通用户。
        target.setActive(1 - target.getActive());
        people.save(target);
    }

    /**
     * 审核举报：decision=0 驳回、5 核实无故退出扣 5 分、10 其他违规扣 10 分。
     * 先以 JPA 悲观写锁读取待审核 complaint；5 分要求该环存在被举报人的自举报（退出时自动生成），
     * 10 分要求不存在自举报。扣分通过 CreditService 记流水，同一环同一目标只扣一次；
     * 最后把该环该目标的全部待审核举报统一更新为处理结果。
     */
    public void auditComplaint(int actorId, int complaintId, int decision) {
        expiryService.expire();
        Checks.require(currentUserService.isAdmin(actorId)
                && (decision == 0 || decision == 5 || decision == 10));
        Complaint complaint = complaints.findPendingForUpdate(complaintId)
                .orElseThrow(IllegalArgumentException::new);
        int circleId = complaint.getCid();
        int target = complaint.getTarget();
        // 退出时系统会写入作者与目标相同的记录。这里用它区分退出待核实和普通违规，前者允许扣 5，后者允许扣 10，0 表示驳回。
        if (decision == 10) {
            Checks.require(complaints.countByCidAndAuthorAndTarget(circleId, target, target) == 0);
        }
        if (decision == 5) {
            Checks.require(complaints.countByCidAndAuthorAndTarget(circleId, target, target) > 0);
        }
        if (decision > 0) {
            creditService.changeScore(
                    target,
                    -decision,
                    decision == 5 ? "无故退出" : "违规",
                    "report:" + circleId + ":" + target);
        }
        String result = decision == 0 ? "驳回" : "扣 " + decision + " 分";
        // 同一个环里多人举报同一人时，按环和目标一起更新待审核记录。扣分在循环外调用一次，避免按举报人数累加。
        List<Complaint> pending = complaints.findByCidAndTargetAndDecision(circleId, target, "待审核");
        for (Complaint item : pending) {
            item.setDecision(result);
        }
        complaints.saveAll(pending);
    }

    public long countCircles() {
        return circles.count();
    }

    public List<Complaint> reports() {
        return complaints.findAllByOrderByIdDesc();
    }

    private static String cleanBody(String body) {
        String text = body == null ? "" : body.strip();
        Checks.require(text.length() <= 200);
        return text;
    }
}
