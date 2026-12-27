package loop.persistence;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import loop.circle.RingView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 【组员三·技能环邀请/交换流程｜Spring Data JPA】circle 表仓库。
 */
public interface CircleRepository extends JpaRepository<Circle, Integer> {

    /** 惰性超时：待确认且 deadline 已到的环改为已超时。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Circle c set c.state = '已超时'
            where c.state = '待确认' and c.deadline <= :now
            """)
    int markTimedOut(@Param("now") LocalDateTime now);

    /** 接受/拒绝/退出/确认教学时锁定技能环行，防止同一环并发状态变化。 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Circle c where c.id=:id")
    Optional<Circle> findByIdForUpdate(@Param("id") Integer id);

    /**
     * 当前用户参与的全部技能环：成员表连接环表，标量子查询统计 accepted=0 的待确认人数。
     */
    @Query("""
            select new loop.circle.RingView(
                c.id, c.state, c.deadline, ml.accepted,
                (select count(ml2) from MemberLink ml2
                  where ml2.cid = c.id and ml2.accepted = 0))
            from Circle c, MemberLink ml
            where ml.cid = c.id and ml.uid = :userId
            order by c.id desc
            """)
    List<RingView> findRingsForUser(@Param("userId") Integer userId);
}
