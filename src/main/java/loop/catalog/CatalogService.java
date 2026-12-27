package loop.catalog;

import java.util.List;
import loop.persistence.OfferRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 【组员三·后台管理/分类缓存】技能分类服务，使用 Spring Data JPA 读取 MySQL，
 * 并通过 Spring Cache + Redis 缓存分类列表。
 */
@Service
public class CatalogService {

    private final SkillRepository skills;

    private final OfferRepository offers;

    public CatalogService(SkillRepository skills, OfferRepository offers) {
        this.offers = offers;
        this.skills = skills;
    }

    /**
     * @Cacheable("catalog")：第一次读或缓存失效后执行方法体查 MySQL 并打印未命中日志，
     * 之后相同调用的结果由 Redis 返回；TTL 和前缀配置在 application.yml。
     */
    // 【组员三】技能列表经常读取、较少修改。缓存命中时 Spring 直接返回结果，方法体里的查库语句不会执行。
    // 新增、改名和删除方法用 @CacheEvict 清理分类缓存，下一次读取再查 MySQL。
    @Cacheable("catalog")
    public List<Skill> list() {
        System.out.println("技能分类缓存未命中，查询 MySQL");
        return skills.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    // 与发布需求时的读锁配合，防止检查引用后又有新需求使用该技能。
    @Transactional
    @CacheEvict(value = "catalog", allEntries = true)
    public void delete(int id) {
        Skill skill = skills.findForUpdateById(id).orElseThrow(IllegalArgumentException::new);
        // 即使需求已经下架，记录仍可能引用分类。这里检查能教与想学两个字段，存在引用就返回 409，前端会给出专门提示。
        if (offers.existsByGiveIdOrWantId(id, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        skills.delete(skill);
    }

    /**
     * 管理员新增/修改分类：id=0 新增，否则按 id 修改。
     * @CacheEvict 在方法成功返回后清空整个 catalog 缓存，下次 list() 重新查库。
     */
    @Transactional
    @CacheEvict(value = "catalog", allEntries = true)
    public void save(int id, String title) {
        if (id == 0) {
            skills.save(new Skill(title));
            return;
        }
        Skill skill = skills.findById(id).orElseThrow(IllegalArgumentException::new);
        skill.setTitle(title);
        skills.save(skill);
    }
}
