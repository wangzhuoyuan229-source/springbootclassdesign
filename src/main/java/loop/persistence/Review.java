package loop.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 【组员三·用户评价｜数据库设计组员一】review 表：一课一评，lid 既是主键也是教学任务编号。
 */
@Entity
@Table(name = "review")
public class Review {

    @Id
    @Column(name = "lid")
    private Integer lid;

    private Integer stars;

    @Column(length = 200)
    private String body;

    protected Review() {
    }

    public Review(Integer lid, Integer stars, String body) {
        this.lid = lid;
        this.stars = stars;
        this.body = body;
    }

    public Integer getLid() {
        return lid;
    }

    public Integer getStars() {
        return stars;
    }

    public String getBody() {
        return body;
    }
}
