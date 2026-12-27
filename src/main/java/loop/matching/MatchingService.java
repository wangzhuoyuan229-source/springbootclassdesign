package loop.matching;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import loop.offer.OfferService;
import loop.offer.OfferView;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 【组员一·智能匹配算法】根据可用交换需求寻找两人互教环或三人循环互补环。
 */
@Service
public class MatchingService {

    private final OfferService offerService;
    private final double weight;

    public MatchingService(
            OfferService offerService,
            @Value("${loop.average-weight}") double weight) {
        this.offerService = offerService;
        this.weight = weight;
    }

    /**
     * 以当前用户 me 的每条需求 a 为起点：
     * 1. 找想学 a 所教技能的 b；若 b 也能教 a 想学的，形成两人环，得分 b 的信用分；
     * 2. 否则找 c，使 b 能教 c 想学的，且 c 能教 a 想学的，形成三人环；
     *    得分 = weight × 其他两人平均信用分 + (1-weight) × 其他两人最低信用分；
     * 3. 路径内用户不重复，最后按推荐分降序。
     */
    public List<MatchResult> match(int me) {
        return rank(offerService.available(), me, weight);
    }

    /**
     * 纯算法部分，与数据库解耦，便于单元测试。offers 需为可用需求列表。
     */
    static List<MatchResult> rank(List<OfferView> offers, int me, double weight) {
        // 【组员一·答辩示例】每条需求写成“教 / 学”。甲 Java / 摄影，乙 JavaScript / Java，丙 摄影 / JavaScript。
        // 从甲出发，甲教乙 Java，乙教丙 JavaScript，丙教甲摄影。按教学方向读 path，所以比较的是前一个人的 teach 和后一个人的 learn。
        // 设有 N 条可用需求，其中 K 条属于我。扫描起点后，每个起点最坏要枚举 N×N 对候选，另需给结果排序。
        List<MatchResult> result = new ArrayList<>();
        for (OfferView a : offers) {
            if (a.uid() != me) {
                continue;
            }
            for (OfferView b : offers) {
                // uid 是发布人编号，id 是需求编号。一个人能发多条需求，所以排除自己要比较 uid。
                // 这里的 
                // 
                //  表示满足任一条件就跳过本次循环，continue 会直接去看下一个 b。
                if (b.uid() == me || a.teach() != b.learn()) {
                    continue;
                }
                if (b.teach() == a.learn()) {
                    // 此时两个方向都能教，直接记录两人环。由于下面是 else，这一对 a、b 不再继续尝试第三人。
                    result.add(new MatchResult(List.of(a, b), b.score()));
                } else {
                    for (OfferView c : offers) {
                        if (c.uid() == me || c.uid() == b.uid()) {
                            continue;
                        }
                        if (b.teach() == c.learn() && c.teach() == a.learn()) {
                            // 手算例子：乙 90 分、丙 70 分，平均 80，最低 70。配置权重 0.6 时结果是 48 + 28 = 76。
                            // 最低分占四成，可以降低分差大的组合的推荐分。下面乘 10 再取整、除以 10.0，是保留一位小数。
                            double points = weight * (b.score() + c.score()) / 2
                                    + (1 - weight) * Math.min(b.score(), c.score());
                            result.add(new MatchResult(
                                    List.of(a, b, c),
                                    Math.round(points * 10) / 10.0));
                        }
                    }
                }
            }
        }
        // MatchResult::points 表示从每个结果取推荐分。默认从小到大，reversed 改成高分在前；这里只排序，不修改用户信用。
        result.sort(Comparator.comparingDouble(MatchResult::points).reversed());
        return result;
    }
}
