package loop.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import loop.offer.OfferView;
import org.junit.jupiter.api.Test;

class MatchingServiceTest {

    private static OfferView offer(int id, int uid, int teach, int learn, int score) {
        return new OfferView(id, uid, teach, learn, "用户" + uid, score, "");
    }

    // 【组员一·答辩 6/6】先读 offer 的五个参数：需求编号、用户编号、教什么、学什么、信用分。
    // 对照下面四条输入手算两条路径，再看断言。测试里需求编号和用户编号恰好相同，实际含义不同。
    // 【组员四·测试讲解｜组员一·算法】先准备需求，再调用 rank，最后用 assertEquals 对比预期与实际。
    // 只看结果数量不够：还要核对路径的编号顺序、推荐分和排名。1e-9 是比较浮点数时允许的误差。
    @Test
    void threePersonCycleWithHigherWeightedScoreRanksFirst() {
        // 小王：摄影(1)→吉他(2)；小李：剪辑(3)→摄影(1)；小张：吉他(2)→剪辑(3)；小陈：吉他(2)→摄影(1)。
        List<OfferView> offers = List.of(
                offer(1, 1, 1, 2, 80),
                offer(2, 2, 3, 1, 95),
                offer(3, 3, 2, 3, 93),
                offer(4, 4, 2, 1, 90));

        List<MatchResult> result = MatchingService.rank(offers, 1, 0.6);

        // 第一个断言检查数量；后面按顺序取需求编号，验证教学方向和排名。小王自己的 80 分不参与评分。
        // 93.6 和 90 是这组固定输入的预期结果。实际演示时，完成教学后的信用变化会影响新一轮推荐。
        assertEquals(2, result.size());
        assertEquals(List.of(1, 2, 3), result.get(0).path().stream().map(OfferView::id).toList());
        assertEquals(3, result.get(0).path().size());
        assertEquals(93.6, result.get(0).points(), 1e-9);
        assertEquals(List.of(1, 4), result.get(1).path().stream().map(OfferView::id).toList());
        assertEquals(90.0, result.get(1).points(), 1e-9);
    }

    @Test
    void afterFirstRoundScoresIncreaseAndSecondRoundTopScoreIs94Point6() {
        // 第一轮完成后，小李 95→96、小张 93→94；加权分 = 0.6×95 + 0.4×94 = 94.6。
        List<OfferView> offers = List.of(
                offer(1, 1, 1, 2, 80),
                offer(2, 2, 3, 1, 96),
                offer(3, 3, 2, 3, 94),
                offer(4, 4, 2, 1, 90));

        List<MatchResult> result = MatchingService.rank(offers, 1, 0.6);

        assertEquals(94.6, result.get(0).points(), 1e-9);
        assertEquals(3, result.get(0).path().size());
        assertEquals(90.0, result.get(1).points(), 1e-9);
    }

    @Test
    void directTwoPersonExchangeUsesOnlyTheOtherMembersScore() {
        List<OfferView> offers = List.of(
                offer(1, 1, 1, 2, 80),
                offer(2, 2, 2, 1, 88));

        List<MatchResult> result = MatchingService.rank(offers, 1, 0.6);

        assertEquals(1, result.size());
        assertEquals(2, result.get(0).path().size());
        assertEquals(88.0, result.get(0).points(), 1e-9);
    }
}
