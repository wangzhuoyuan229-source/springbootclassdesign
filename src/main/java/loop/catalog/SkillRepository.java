package loop.catalog;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 【组员三·后台管理｜JPA】技能分类的数据访问接口。
 * 继承 JpaRepository 后自动获得 findAll、findById、save 等标准方法。
 */
public interface SkillRepository extends JpaRepository<Skill, Integer> {

    /** 发布需求时用 JPA 查询校验两个技能编号都存在。 */
    @Lock(LockModeType.PESSIMISTIC_READ)
    List<Skill> findByIdIn(Collection<Integer> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    java.util.Optional<Skill> findForUpdateById(Integer id);
}
