package loop.admin;

import java.security.Principal;
import loop.common.CurrentUserService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 【组员三·后台管理】处理 /act 中 op=skill、op=deleteSkill、op=toggle、op=audit。
 */
@RestController
public class AdminController {

    private final AdminService adminService;
    private final CurrentUserService currentUserService;

    public AdminController(AdminService adminService, CurrentUserService currentUserService) {
        this.adminService = adminService;
        this.currentUserService = currentUserService;
    }

    /** op=skill：id=0 新增分类，否则修改该分类，body=分类名称。 */
    // 【组员三】管理操作按 op 分发。skill 的 id 指技能，toggle 的 id 指目标用户，audit 的 id 指举报记录。
    // 管理员本人的编号由当前登录身份确定，不能把操作对象的编号当成操作者编号。
    @PostMapping(value = "/act", params = "op=skill")
    public void saveCategory(
            Principal principal,
            @RequestParam(value = "id", defaultValue = "0") int categoryId,
            @RequestParam(value = "body", defaultValue = "") String body) {
        adminService.saveCategory(currentUserService.requireUserId(principal), categoryId, body);
    }

    @PostMapping(value = "/act", params = "op=deleteSkill")
    public void deleteCategory(Principal principal, @RequestParam("id") int categoryId) {
        adminService.deleteCategory(currentUserService.requireUserId(principal), categoryId);
    }

    /** op=toggle：id=要启用/停用的普通用户。 */
    @PostMapping(value = "/act", params = "op=toggle")
    public void toggleAccount(
            Principal principal,
            @RequestParam(value = "id", defaultValue = "0") int targetUserId) {
        adminService.toggleAccount(currentUserService.requireUserId(principal), targetUserId);
    }

    /** op=audit：id=举报编号，n=处理结果（0 驳回、5 扣 5 分、10 扣 10 分）。 */
    @PostMapping(value = "/act", params = "op=audit")
    public void auditComplaint(
            Principal principal,
            @RequestParam(value = "id", defaultValue = "0") int complaintId,
            @RequestParam(value = "n", defaultValue = "0") int decision) {
        adminService.auditComplaint(
                currentUserService.requireUserId(principal),
                complaintId,
                decision);
    }
}
