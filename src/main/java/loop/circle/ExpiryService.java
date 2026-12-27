package loop.circle;

import java.time.LocalDateTime;
import loop.persistence.CircleRepository;
import loop.persistence.OfferRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 【组员三·技能环邀请/交换流程】惰性处理邀请超时（Spring Data JPA）。
 *
 * <p>每次 /data 或 /act 进入业务前调用：把到期的“待确认”技能环改为“已超时”，
 * 再释放这些环占用的需求（cid 置空），让需求重新进入可匹配池。
 * 采用惰性判断而不是定时任务，所以只在有请求访问时生效；进行中的教学不自动超时。</p>
 */
@Service
public class ExpiryService {

    private final CircleRepository circles;
    private final OfferRepository offers;

    public ExpiryService(CircleRepository circles, OfferRepository offers) {
        this.circles = circles;
        this.offers = offers;
    }

    @Transactional
    public void expire() {
        // 【组员三】到点后什么时候处理？例如刷新页面会从 DashboardService.load 进入这里，先改环状态，再释放关联需求。
        // 这是请求触发的检查，不能承诺截止的那一秒页面会自动变化。
        circles.markTimedOut(LocalDateTime.now());
        offers.releaseTimedOutOffers();
    }
}
