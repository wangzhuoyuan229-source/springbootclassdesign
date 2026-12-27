package loop.review;

import java.security.Principal;
import loop.common.CurrentUserService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 【组员三·用户评价/成员举报】处理 /act 中 op=review、op=report。
 */
@RestController
public class ReviewController {

    private final ReviewService reviewService;
    private final CurrentUserService currentUserService;

    public ReviewController(ReviewService reviewService, CurrentUserService currentUserService) {
        this.reviewService = reviewService;
        this.currentUserService = currentUserService;
    }

    /** op=review：id=教学任务编号，n=1～5 星，body=评语。 */
    // 【组员三】评价时 id 是课程，n 是星级。举报时 id 是技能环，n 是被举报人。先看 op 再读字段，避免把两个接口混在一起。
    @PostMapping(value = "/act", params = "op=review")
    public void review(
            Principal principal,
            @RequestParam("id") int lessonId,
            @RequestParam("n") int stars,
            @RequestParam(value = "body", defaultValue = "") String body) {
        reviewService.review(
                currentUserService.requireUserId(principal),
                lessonId,
                stars,
                body);
    }

    /** op=report：id=技能环编号，n=被举报人，body=举报原因。 */
    @PostMapping(value = "/act", params = "op=report")
    public void report(
            Principal principal,
            @RequestParam("id") int circleId,
            @RequestParam("n") int targetId,
            @RequestParam(value = "body", defaultValue = "") String body) {
        reviewService.report(
                currentUserService.requireUserId(principal),
                circleId,
                targetId,
                body);
    }
}
