package loop.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * 【组员三·信用评分｜数据库设计组员一】ledger 表：信用变动流水，ref 唯一防重复记账。
 * created 列由数据库 DEFAULT CURRENT_TIMESTAMP 填充，JPA 插入时不写该列。
 */
@Entity
@Table(name = "ledger")
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private Integer uid;
    private Integer delta;

    @Column(length = 60)
    private String reason;

    @Column(length = 50, unique = true)
    private String ref;

    @Column(insertable = false, updatable = false)
    private LocalDateTime created;

    protected LedgerEntry() {
    }

    public LedgerEntry(Integer uid, Integer delta, String reason, String ref) {
        this.uid = uid;
        this.delta = delta;
        this.reason = reason;
        this.ref = ref;
    }

    public Integer getId() {
        return id;
    }

    public Integer getUid() {
        return uid;
    }

    public Integer getDelta() {
        return delta;
    }

    public String getReason() {
        return reason;
    }

    public String getRef() {
        return ref;
    }

    public LocalDateTime getCreated() {
        return created;
    }
}
