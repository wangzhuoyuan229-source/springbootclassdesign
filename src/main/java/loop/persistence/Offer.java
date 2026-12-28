package loop.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 【组员二·需求管理｜数据库设计组员一】offer 表 JPA 实体：一条交换需求。
 * 【组员一·JPA 追问】@Entity 声明实体，@Table 指定表，@Id 标识主键，@Column 将 giveId 映射到 give_id。
 * 对照 OfferRepository.findAvailable，JPQL 用实体属性 o.giveId，查询结果中的对应值就是算法读取的 teach()。
 */
@Entity
@Table(name = "offer")
public class Offer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private Integer uid;

    @Column(name = "give_id")
    private Integer giveId;

    @Column(name = "want_id")
    private Integer wantId;

    @Column(length = 160)
    private String note;

    /** 所属技能环编号；NULL 表示需求空闲，可被浏览和邀请。 */
    private Integer cid;

    /** 1 表示可展示；0 表示已逻辑下架。 */
    private Integer visible;

    protected Offer() {
    }

    public Offer(Integer uid, Integer giveId, Integer wantId, String note) {
        this.uid = uid;
        this.giveId = giveId;
        this.wantId = wantId;
        this.note = note;
        this.visible = 1;
    }

    public Integer getId() {
        return id;
    }

    public Integer getUid() {
        return uid;
    }

    public Integer getGiveId() {
        return giveId;
    }

    public Integer getWantId() {
        return wantId;
    }

    public String getNote() {
        return note;
    }

    public Integer getCid() {
        return cid;
    }

    public Integer getVisible() {
        return visible;
    }
}
