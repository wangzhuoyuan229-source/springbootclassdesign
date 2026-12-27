package loop.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 【组员一·数据库设计｜JPA 实体】person 表：账号、个人资料、信用分、启用/管理员标记。
 */
@Entity
@Table(name = "person")
public class Person {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 32)
    private String name;

    @Column(length = 100)
    private String pw;

    @Column(columnDefinition = "MEDIUMTEXT")
    private String avatar;

    private Integer score;
    private Integer active;
    private Integer admin;

    protected Person() {
    }

    /**
     * 注册新账号时使用的构造器：显式赋默认值，避免 JPA 插入 NULL 绕过数据库默认值。
     */
    public Person(String name, String pw) {
        this.name = name;
        this.pw = pw;
        this.score = 80;
        this.active = 1;
        this.admin = 0;
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPw() {
        return pw;
    }

    public String getAvatar() {
        return avatar;
    }

    public Integer getScore() {
        return score;
    }

    public Integer getActive() {
        return active;
    }

    public Integer getAdmin() {
        return admin;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public void setActive(Integer active) {
        this.active = active;
    }
}
