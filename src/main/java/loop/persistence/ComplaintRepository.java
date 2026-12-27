package loop.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 【组员三·后台举报审核｜Spring Data JPA】complaint 表仓库。
 */
public interface ComplaintRepository extends JpaRepository<Complaint, Integer> {

    List<Complaint> findAllByOrderByIdDesc();

    /** 审核前锁住待审核举报行，避免重复审核。 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Complaint c where c.id=:id and c.decision='待审核'")
    Optional<Complaint> findPendingForUpdate(@Param("id") Integer id);

    long countByCidAndAuthorAndTarget(Integer cid, Integer author, Integer target);

    List<Complaint> findByCidAndTargetAndDecision(Integer cid, Integer target, String decision);

    boolean existsByCidAndAuthorAndTarget(Integer cid, Integer author, Integer target);
}
