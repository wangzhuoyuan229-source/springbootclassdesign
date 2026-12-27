package loop.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;

/**
 * 【组员三·后台管理｜JPA 实体】技能分类，对应数据库 skill 表。
 *
 * <p>实现 Serializable 是为了让 Spring Cache 的 Redis 默认序列化器能缓存分类列表。
 * 表结构和初始分类由组员一设计的 schema.sql 维护，Hibernate 不自动改表。</p>
 */
@Entity
@Table(name = "skill")
public class Skill implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 32)
    private String title;

    protected Skill() {
    }

    public Skill(String title) {
        this.title = title;
    }

    public Integer getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }
}
