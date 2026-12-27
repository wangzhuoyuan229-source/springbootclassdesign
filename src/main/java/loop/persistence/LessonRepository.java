package loop.persistence;

import java.util.List;
import loop.circle.TaskView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 【组员三·教学任务｜Spring Data JPA】lesson 表仓库。
 */
public interface LessonRepository extends JpaRepository<Lesson, Integer> {

    long countByCidAndDone(Integer cid, Integer done);

    /** 当前用户所在技能环的全部教学任务，左连接可有可无的 review。 */
    @Query("""
            select new loop.circle.TaskView(
                l.id, l.cid, l.teacher, l.student, l.sid, l.done, r.stars, r.body)
            from Lesson l left join Review r on r.lid = l.id
            where l.cid in (select ml.cid from MemberLink ml where ml.uid = :userId)
            """)
    List<TaskView> findTasksForUser(@Param("userId") Integer userId);
}
