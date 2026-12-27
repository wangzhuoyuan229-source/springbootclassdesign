package loop.offer;

import java.util.List;
import loop.catalog.SkillRepository;
import loop.circle.ExpiryService;
import loop.common.Checks;
import loop.common.CurrentUserService;
import loop.persistence.Offer;
import loop.persistence.OfferRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 【组员二·技能发布/技能需求管理】交换需求的查询、发布和下架，全部通过 Spring Data JPA 完成。
 */
@Service
public class OfferService {

    private final OfferRepository offers;
    private final SkillRepository skills;
    private final CurrentUserService currentUserService;
    private final ExpiryService expiryService;

    public OfferService(
            OfferRepository offers,
            SkillRepository skills,
            CurrentUserService currentUserService,
            ExpiryService expiryService) {
        this.offers = offers;
        this.skills = skills;
        this.currentUserService = currentUserService;
        this.expiryService = expiryService;
    }

    /**
     * 当前可用需求：未下架 visible=1、发布人为启用的普通用户（active=1、admin=0）、未被技能环占用 cid IS NULL。
     * /data 的 offers 和 MatchingService 的候选都来自这里，新发布的排前面。
     */
    public List<OfferView> available() {
        return offers.findAvailable();
    }

    /**
     * 发布交换需求：uid 来自当前登录人，giveId=能教技能，wantId=想学技能，note=备注。
     * 校验：能教和想学不能相同；备注去首尾空白后不超过 160 字；两个技能 ID 都能在 skill 表查到。
     * 新 Offer 实体的 cid 默认 null、visible 默认 1，保存后立即进入可用列表和匹配候选。
     */
    @Transactional
    public void publish(int userId, int giveId, int wantId, String body) {
        Checks.require(!currentUserService.isAdmin(userId));
        expiryService.expire();
        String note = body == null ? "" : body.strip();
        Checks.require(note.length() <= 200);
        // 为什么判断数量等于 2？先排除自己教和学的是同一项，再查库确认两个不同编号都存在。
        // 前面虽然检查了 200，这里还要求不超过 160。实际发布上限是 160，与 offer.note 列及页面输入框一致。
        Checks.require(giveId != wantId
                && note.length() <= 160
                && skills.findByIdIn(List.of(giveId, wantId)).size() == 2);
        offers.save(new Offer(userId, giveId, wantId, note));
    }

    /**
     * 下架需求（逻辑删除）：把 visible 从 1 改成 0，不删除记录。
     * 只有发布人自己或管理员、且需求未被技能环占用（cid IS NULL）时才能成功；必须恰好影响 1 行。
     */
    @Transactional
    public void hide(int userId, int offerId) {
        expiryService.expire();
        // 读法：问号前是判断条件，管理员走第一条更新，普通用户走带发布人条件的更新。
        // 更新 0 行可能是需求不存在、已被环占用或不属于自己。下架只改 visible，历史记录仍在。
        int updated = currentUserService.isAdmin(userId)
                ? offers.hideAsAdmin(offerId)
                : offers.hideOwn(offerId, userId);
        Checks.require(updated == 1);
    }
}
