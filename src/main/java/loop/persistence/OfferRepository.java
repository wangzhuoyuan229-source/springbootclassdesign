package loop.persistence;

import java.util.List;
import loop.offer.OfferView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 【组员二·需求管理｜Spring Data JPA】offer 表仓库。
 */
public interface OfferRepository extends JpaRepository<Offer, Integer> {

    // 【组员二·数据库追问】接口没有实现类也能调用，因为 Spring Data JPA 会生成代理。
    // 读方法名：exists 表示问有没有，By 后面是查询条件，Or 表示能教或想学任一字段引用该技能就算使用过。
    boolean existsByGiveIdOrWantId(Integer giveId, Integer wantId);

    /**
     * 可用需求投影：未下架、发布人为启用的普通用户、未被技能环占用，按需求 id 倒序。
     * JPQL 构造器表达式直接映射为 OfferView，不返回实体给前端。
     */
    @Query("""
            select new loop.offer.OfferView(
                o.id, o.uid, o.giveId, o.wantId, p.name, p.score, o.note)
            from Offer o, Person p
            where p.id = o.uid and o.visible = 1 and p.active = 1 and p.admin = 0 and o.cid is null
            order by o.id desc
            """)
    List<OfferView> findAvailable();

    /** 发布人/管理员下架：JPQL 条件更新，返回受影响行数用于业务断言。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Offer o set o.visible = 0
            where o.id = :offerId and o.cid is null and o.uid = :userId
            """)
    int hideOwn(@Param("offerId") Integer offerId, @Param("userId") Integer userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Offer o set o.visible = 0
            where o.id = :offerId and o.cid is null
            """)
    int hideAsAdmin(@Param("offerId") Integer offerId);

    /** 邀请时按条件占用需求：只有仍空闲且可见的需求才允许被写入 cid。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Offer o set o.cid = :circleId
            where o.id = :offerId and o.cid is null and o.visible = 1
            """)
    int claim(@Param("offerId") Integer offerId, @Param("circleId") Integer circleId);

    /** 拒绝/退出后释放该技能环占用的需求。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Offer o set o.cid = null where o.cid = :circleId")
    int releaseByCircleId(@Param("circleId") Integer circleId);

    /** 超时环释放需求：JPQL 子查询定位所有状态为“已超时”的环。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Offer o set o.cid = null
            where o.cid in (select c.id from Circle c where c.state = '已超时')
            """)
    int releaseTimedOutOffers();
}
