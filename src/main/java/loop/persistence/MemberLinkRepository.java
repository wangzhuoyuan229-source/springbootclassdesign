package loop.persistence;

import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 【组员三·技能环答复｜Spring Data JPA】member_link 表仓库（复合主键 cid+uid）。
 */
public interface MemberLinkRepository extends JpaRepository<MemberLink, MemberLink.Key> {

    Optional<MemberLink> findByCidAndUid(Integer cid, Integer uid);

    long countByCidAndAccepted(Integer cid, Integer accepted);

    long countByCidAndUidIn(Integer cid, Collection<Integer> userIds);

    boolean existsByCidAndUid(Integer cid, Integer uid);
}
