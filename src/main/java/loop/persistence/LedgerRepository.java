package loop.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 【组员三·信用流水｜Spring Data JPA】ledger 表仓库。
 */
public interface LedgerRepository extends JpaRepository<LedgerEntry, Integer> {

    boolean existsByRef(String ref);

    List<LedgerEntry> findByUidOrderByIdDesc(Integer uid);

    List<LedgerEntry> findAllByOrderByIdDesc();
}
