package loop.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 【组员三·后台管理/用户评价｜数据库设计组员一】complaint 表：成员举报及管理员审核结果。
 */
@Entity
@Table(name = "complaint")
public class Complaint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private Integer cid;
    private Integer author;
    private Integer target;

    @Column(length = 200)
    private String body;

    @Column(length = 40)
    private String decision;

    protected Complaint() {
    }

    /** 新建举报/退出待核实记录，初始状态固定为“待审核”。 */
    public Complaint(Integer cid, Integer author, Integer target, String body) {
        this.cid = cid;
        this.author = author;
        this.target = target;
        this.body = body;
        this.decision = "待审核";
    }

    public Integer getId() {
        return id;
    }

    public Integer getCid() {
        return cid;
    }

    public Integer getAuthor() {
        return author;
    }

    public Integer getTarget() {
        return target;
    }

    public String getBody() {
        return body;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }
}
