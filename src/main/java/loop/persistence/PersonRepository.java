package loop.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 【组员二·注册/登录/个人信息｜Spring Data JPA】person 表仓库。
 */
public interface PersonRepository extends JpaRepository<Person, Integer> {

    Optional<Person> findByNameAndActive(String name, Integer active);

    boolean existsByName(String name);

    /** 信用增减前锁定用户行，对应 JPA 悲观写锁 SELECT ... FOR UPDATE。 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Person p where p.id=:id")
    Optional<Person> findByIdForUpdate(@Param("id") Integer id);
}
