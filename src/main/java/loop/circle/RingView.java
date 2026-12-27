package loop.circle;

import java.time.LocalDateTime;

/**
 * 【组员三·技能环交换流程｜JPA 查询投影】当前用户参与的技能环和待确认人数。
 */
public record RingView(
        Integer id, String state, LocalDateTime deadline, Integer accepted, long pending) {
}
