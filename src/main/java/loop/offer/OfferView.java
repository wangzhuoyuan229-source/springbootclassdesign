package loop.offer;

/**
 * 【组员二·需求管理｜JPA 查询投影】供前端和匹配服务使用的交换需求视图。
 *
 * <p>这是只读 DTO，不是数据库实体；真正的 offer 表实体是 {@link loop.persistence.Offer}。
 * id=需求编号，uid=发布人，teach=能教技能(give_id)，learn=想学技能(want_id)，
 * name/score=发布人姓名/信用分，note=备注。</p>
 */
// 【组员二】读一条返回记录：id 找这条需求，uid 找发布人，teach 和 learn 是技能编号。
// 对照 OfferRepository.findAvailable 的 select new，构造参数按位置对应，giveId 传给 teach，wantId 传给 learn。
public record OfferView(int id, int uid, int teach, int learn, String name, int score, String note) {
}
