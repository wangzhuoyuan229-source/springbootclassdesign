package loop.offer;

import java.security.Principal;
import loop.common.CurrentUserService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 【组员二·技能发布/需求管理】处理 /act 中 op=post、op=hide 的请求。
 *
 * <p>沿用原有统一入口：前端仍 POST /act，Spring MVC 根据参数 op 的值路由到对应模块的控制器。</p>
 */
@RestController
public class DemandController {

    private final OfferService offerService;
    private final CurrentUserService currentUserService;

    public DemandController(OfferService offerService, CurrentUserService currentUserService) {
        this.offerService = offerService;
        this.currentUserService = currentUserService;
    }

    /** op=post：id 是能教技能，n 是想学技能，body 是备注。 */
    // 【组员二·跟一次发布】offers.js 调用 form，core.js 把表单发到 /act。Spring 看到 op=post 就选这个方法。
    // @RequestParam 把名为 id 的字段绑定到 giveId，把 n 绑定到 wantId。下架时 op=hide，同名 id 的含义变为需求编号。
    @PostMapping(value = "/act", params = "op=post")
    public void publish(
            Principal principal,
            @RequestParam(value = "id", defaultValue = "0") int giveId,
            @RequestParam(value = "n", defaultValue = "0") int wantId,
            @RequestParam(value = "body", defaultValue = "") String body) {
        offerService.publish(currentUserService.requireUserId(principal), giveId, wantId, body);
    }

    /** op=hide：id 是需求编号。 */
    @PostMapping(value = "/act", params = "op=hide")
    public void hide(
            Principal principal,
            @RequestParam(value = "id", defaultValue = "0") int offerId) {
        offerService.hide(currentUserService.requireUserId(principal), offerId);
    }
}
