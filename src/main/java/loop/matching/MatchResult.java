package loop.matching;

import java.util.List;
import loop.offer.OfferView;

/**
 * 【组员一·智能匹配算法】一条推荐路径（2 人或 3 人）及其推荐分。
 */
// 【组员一】record 适合装一组返回数据。path() 取得有顺序的需求列表，points() 取得整条路径的分数。
// 【组员一·结果展示】path 中是有序的需求对象。[1, 2, 3] 表示第 1 条需求的发布人教第 2 位，第 2 位教第 3 位，第 3 位教回第 1 位。
// matching.js 展示 points，发邀请时按顺序取需求编号。推荐只反映查询时的状态，邀请时还需重新校验占用情况。
public record MatchResult(List<OfferView> path, double points) {
}
