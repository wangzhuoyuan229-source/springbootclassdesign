package loop.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

/**
 * 【组员三·技能环交换流程｜数据库设计组员一】member_link 表：技能环成员使用哪条需求、是否接受邀请。
 * 复合主键 (cid, uid) 用 @IdClass 表达。
 */
@Entity
@Table(name = "member_link")
@IdClass(MemberLink.Key.class)
public class MemberLink {

    @Id
    @Column(name = "cid")
    private Integer cid;

    @Id
    @Column(name = "uid")
    private Integer uid;

    @Column(name = "oid")
    private Integer oid;

    private Integer accepted;

    protected MemberLink() {
    }

    public MemberLink(Integer cid, Integer oid, Integer uid, Integer accepted) {
        this.cid = cid;
        this.oid = oid;
        this.uid = uid;
        this.accepted = accepted;
    }

    public Integer getCid() {
        return cid;
    }

    public Integer getUid() {
        return uid;
    }

    public Integer getOid() {
        return oid;
    }

    public Integer getAccepted() {
        return accepted;
    }

    public void setAccepted(Integer accepted) {
        this.accepted = accepted;
    }

    /** JPA 复合主键类：字段名、类型与实体 @Id 属性一一对应。 */
    public static class Key implements Serializable {
        private static final long serialVersionUID = 1L;
        private Integer cid;
        private Integer uid;

        protected Key() {
        }

        public Key(Integer cid, Integer uid) {
            this.cid = cid;
            this.uid = uid;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Key key)) return false;
            return Objects.equals(cid, key.cid) && Objects.equals(uid, key.uid);
        }

        @Override
        public int hashCode() {
            return Objects.hash(cid, uid);
        }
    }
}
