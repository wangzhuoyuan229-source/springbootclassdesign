package loop.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * 【组员三·技能环交换流程｜数据库设计组员一】circle 表 JPA 实体：技能环状态与邀请截止时间。
 */
@Entity
@Table(name = "circle")
public class Circle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(length = 20)
    private String state;

    @Column(columnDefinition = "DATETIME")
    private LocalDateTime deadline;

    protected Circle() {
    }

    public Circle(String state, LocalDateTime deadline) {
        this.state = state;
        this.deadline = deadline;
    }

    public Integer getId() {
        return id;
    }

    public String getState() {
        return state;
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }

    public void setState(String state) {
        this.state = state;
    }
}
