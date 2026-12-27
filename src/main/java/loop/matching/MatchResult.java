package loop.matching;

import java.util.List;
import loop.offer.OfferView;

/**
 * 【组员一·智能匹配算法】一条推荐路径（2 人或 3 人）及其推荐分。
 */
// 【组员一】record 适合装一组返回数据。path() 取得有顺序的需求列表，points() 取得整条路径的分数。
// 例如页面按 path 画出教学方向，邀请时再把列表里的需求编号按顺序传回来。
public record MatchResult(List<OfferView> path, double points) {
}
