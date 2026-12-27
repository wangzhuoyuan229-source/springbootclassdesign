package loop.circle;

import java.security.Principal;
import loop.common.CurrentUserService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 【组员三·技能环邀请/交换流程】处理 /act 中邀请、答复、退出、确认已学五类操作。
 */
@RestController
public class CircleController {

    private final CircleService circleService;
    private final CurrentUserService currentUserService;

    public CircleController(CircleService circleService, CurrentUserService currentUserService) {
        this.circleService = circleService;
        this.currentUserService = currentUserService;
    }

    /** op=invite：body 是前端所选推荐路径的需求编号，如 "3,1,2"。 */
    // 【组员三·答辩起点】邀请传一串需求编号，接受、拒绝、退出传环编号，确认已学传课程编号。
    // 例如环 7 中有课程 21 和 22。接受邀请用 id=7，确认第 21 节课用 id=21，后端再根据课程找到环。
    @PostMapping(value = "/act", params = "op=invite")
    public void invite(
            Principal principal,
            @RequestParam(value = "body", defaultValue = "") String ids) {
        circleService.invite(currentUserService.requireUserId(principal), ids);
    }

    @PostMapping(value = "/act", params = "op=accept")
    public void accept(Principal principal, @RequestParam("id") int circleId) {
        circleService.accept(currentUserService.requireUserId(principal), circleId);
    }

    @PostMapping(value = "/act", params = "op=reject")
    public void reject(Principal principal, @RequestParam("id") int circleId) {
        circleService.reject(currentUserService.requireUserId(principal), circleId);
    }

    @PostMapping(value = "/act", params = "op=exit")
    public void exit(Principal principal, @RequestParam("id") int circleId, @RequestParam("body") String reason) {
        circleService.exit(currentUserService.requireUserId(principal), circleId, reason);
    }

    /** op=done：id 是 lesson 编号，表示学员确认已学。 */
    @PostMapping(value = "/act", params = "op=done")
    public void completeLesson(Principal principal, @RequestParam("id") int lessonId) {
        circleService.completeLesson(currentUserService.requireUserId(principal), lessonId);
    }
}
