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

    // 【组员一·答辩 5/6】Spring 注入需求服务和配置权重。0.6 是当前设计取值，未做最优性验证。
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
        // available() 只取启用的普通用户发布、可见且未占用的需求。查询条件见 OfferRepository.findAvailable。
        // match 获取数据，rank 只接收参数做计算，因此单元测试可以直接传入四条需求，不用连接数据库。
        return rank(offerService.available(), me, weight);
    }

    /**
     * 纯算法部分，与数据库解耦，便于单元测试。offers 需为可用需求列表。
     */
    static List<MatchResult> rank(List<OfferView> offers, int me, double weight) {
        // 对照 MatchingServiceTest 第一个用例，按“教 / 学”读需求。技能编号 1、2、3 分别是摄影、吉他、剪辑。
        // 需求 1 小王：摄影 / 吉他；需求 2 小李：剪辑 / 摄影；需求 3 小张：吉他 / 剪辑；需求 4 小陈：吉他 / 摄影。
        // 这是按技能编号匹配、按信用加权排序的规则算法。每条路径都从当前用户开始，沿教学方向阅读。
        // 设有 N 条可用需求，其中 K 条属于我。扫描起点后，每个起点最坏要枚举 N×N 对候选，另需给结果排序。
        // R 为结果数，总时间上界 O(N + K*N² + R*log R)。若要减少扫描，可按想学的技能预先分组。
        List<MatchResult> result = new ArrayList<>();
        // 第一步：固定起点 a。跳过别人的需求，保留小王自己的每条需求，分别尝试匹配。
        for (OfferView a : offers) {
            if (a.uid() != me) {
                continue;
            }
            for (OfferView b : offers) {
                // uid 是发布人编号，id 是需求编号。一个人能发多条需求，所以排除自己要比较 uid。
                // 第二步：谁想学小王能教的摄影？小李和小陈都符合。|| 表示任一条件成立就跳过当前 b。
                // 小张想学剪辑，不能直接接在小王后面，但仍可能是第三个人 c。
                if (b.uid() == me || a.teach() != b.learn()) {
                    continue;
                }
                if (b.teach() == a.learn()) {
                    // 小陈能教小王吉他，形成两人环 [1, 4]，取小陈的 90 分。
                    // else 只针对当前这一对需求。能直接互教就不继续为这对找 c，其他 b 仍会参与匹配。
                    result.add(new MatchResult(List.of(a, b), b.score()));
                } else {
                    // 第三步：小李能教剪辑，无法直接教小王吉他。找一位不同于两人的 c 补齐教学关系。
                    for (OfferView c : offers) {
                        if (c.uid() == me || c.uid() == b.uid()) {
                            continue;
                        }
                        // 两个条件要同时成立：小李教小张剪辑，小张教小王吉他。加上小王教小李摄影，得到 [1, 2, 3]。
                        if (b.teach() == c.learn() && c.teach() == a.learn()) {
                            // 小王是发起人，只比较其他成员。小李 95、小张 93，平均 94，最低 93，得分 94×0.6 + 93×0.4 = 93.6。
                            // 追问：若换成 98 和 90，平均仍为 94，得分降为 92.4。平均分相同，最低分更高的组合优先。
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
        // 本例 [1, 2, 3] 的 93.6 高于 [1, 4] 的 90。排名由分数决定，人数没有额外加分。接着看第一个单元测试。
        return result;
    }
}
