package loop.persistence;

import java.util.List;
import loop.review.ReviewView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * 【组员三·用户评价｜Spring Data JPA】review 表仓库，主键是教学任务编号 lid。
 */
public interface ReviewRepository extends JpaRepository<Review, Integer> {

    @Query("""
            select new loop.review.ReviewView(l.teacher, r.stars, r.body)
            from Review r, Lesson l
            where r.lid = l.id
            """)
    List<ReviewView> findAllViews();
}
