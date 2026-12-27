package loop.review;

import java.util.List;
import loop.circle.ExpiryService;
import loop.common.Checks;
import loop.persistence.Circle;
import loop.persistence.CircleRepository;
import loop.persistence.Complaint;
import loop.persistence.ComplaintRepository;
import loop.persistence.LedgerRepository;
import loop.persistence.Lesson;
import loop.persistence.LessonRepository;
import loop.persistence.MemberLinkRepository;
import loop.persistence.Review;
import loop.persistence.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 【组员三·用户评价】教学评价与成员举报（Spring Data JPA）。
 */
@Service
@Transactional
public class ReviewService {

    private final ReviewRepository reviews;
    private final LessonRepository lessons;
    private final CircleRepository circles;
    private final MemberLinkRepository memberLinks;
    private final LedgerRepository ledger;
    private final ComplaintRepository complaints;
    private final ExpiryService expiryService;

    public ReviewService(
            ReviewRepository reviews,
            LessonRepository lessons,
            CircleRepository circles,
            MemberLinkRepository memberLinks,
            LedgerRepository ledger,
            ComplaintRepository complaints,
            ExpiryService expiryService) {
        this.reviews = reviews;
        this.lessons = lessons;
        this.circles = circles;
        this.memberLinks = memberLinks;
        this.ledger = ledger;
        this.complaints = complaints;
        this.expiryService = expiryService;
    }

    /**
     * 学员评价自己已完成的教学：1～5 星且评语非空，备注去首尾空白后不超过 200 字。
     * 只有该课的 student、done=1 且技能环已完成或已终止时才能保存；review.lid 是主键，一课只能评一次。
     */
    public void review(int userId, int lessonId, int stars, String body) {
        expiryService.expire();
        String text = cleanBody(body);
        Checks.require(stars >= 1 && stars <= 5 && !text.isBlank());
        Lesson lesson = lessons.findById(lessonId).orElseThrow(IllegalArgumentException::new);
        Checks.require(Integer.valueOf(userId).equals(lesson.getStudent())
                && Integer.valueOf(1).equals(lesson.getDone()));
        Circle circle = circles.findById(lesson.getCid()).orElseThrow(IllegalArgumentException::new);
        // 追问：为什么确认一节课后不一定立刻能评价？还要等整个环完成或终止。即使环终止，也只能评价本人已学完的课。
        Checks.require("已完成".equals(circle.getState()) || "已终止".equals(circle.getState()));
        Checks.require(!reviews.existsById(lessonId));
        reviews.saveAndFlush(new Review(lessonId, stars, text));
    }

    /**
     * 同一技能环成员举报另一成员：举报人、被举报人都必须是该环成员，原因非空且不超过 200 字。
     * 同一技能环对同一目标若已产生信用流水（report:环id:被举报人id）则拒绝；
     * complaint 的 (cid,author,target) 唯一约束防止同一人重复举报同一目标。
     */
    public void report(int userId, int circleId, int targetId, String body) {
        expiryService.expire();
        String text = cleanBody(body);
        Checks.require(!ledger.existsByRef("report:" + circleId + ":" + targetId));
        // 两人必须不同，而且在同一个环的成员表里能同时查到。联合主键保证每人每环最多一行，所以计数为 2 才通过。
        Checks.require(targetId != userId
                && !text.isBlank()
                && memberLinks.countByCidAndUidIn(circleId, List.of(targetId, userId)) == 2);
        Checks.require(!complaints.existsByCidAndAuthorAndTarget(circleId, userId, targetId));
        complaints.saveAndFlush(new Complaint(circleId, userId, targetId, text));
    }

    /** 所有已登录用户可读的教学评价，用于个人主页展示。 */
    public List<ReviewView> reviews() {
        return reviews.findAllViews();
    }

    private static String cleanBody(String body) {
        String text = body == null ? "" : body.strip();
        Checks.require(text.length() <= 200);
        return text;
    }
}
