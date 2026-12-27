package loop.circle;

/**
 * 【组员三·教学任务｜JPA 查询投影】lesson 字段加可选评价。
 */
public record TaskView(
        Integer id, Integer cid, Integer teacher, Integer student,
        Integer sid, Integer done, Integer stars, String body) {
}
