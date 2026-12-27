package loop.review;

/**
 * 【组员三·用户评价｜JPA 查询投影】某位教师收到的星级和评语。
 */
public record ReviewView(Integer teacher, Integer stars, String body) {
}
