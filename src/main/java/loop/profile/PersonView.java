package loop.profile;

/**
 * 【组员二·个人信息｜JPA 查询投影】个人主页列表的公开字段，不含密码 pw。
 * rating 是 review.stars 按教师求平均并保留一位小数的结果，没有评价时为 null。
 */
public record PersonView(
        Integer id, String name, Integer score, Integer active, String avatar, Double rating) {
}
