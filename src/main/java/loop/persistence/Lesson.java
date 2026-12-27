package loop.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 【组员三·技能环教学流程｜数据库设计组员一】lesson 表：环内实际教学分工。
 * teacher 教 student，sid 是技能编号；done=0 待确认、1 已确认完成。
 */
@Entity
@Table(name = "lesson")
public class Lesson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private Integer cid;
    private Integer teacher;
    private Integer student;
    private Integer sid;
    private Integer done;

    protected Lesson() {
    }

    public Lesson(Integer cid, Integer teacher, Integer student, Integer sid) {
        this.cid = cid;
        this.teacher = teacher;
        this.student = student;
        this.sid = sid;
        this.done = 0;
    }

    public Integer getId() {
        return id;
    }

    public Integer getCid() {
        return cid;
    }

    public Integer getTeacher() {
        return teacher;
    }

    public Integer getStudent() {
        return student;
    }

    public Integer getSid() {
        return sid;
    }

    public Integer getDone() {
        return done;
    }

    public void setDone(Integer done) {
        this.done = done;
    }
}
