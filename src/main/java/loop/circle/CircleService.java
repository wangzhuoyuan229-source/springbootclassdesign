package loop.circle;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import loop.common.Checks;
import loop.common.CurrentUserService;
import loop.credit.CreditService;
import loop.matching.MatchResult;
import loop.matching.MatchingService;
import loop.offer.OfferView;
import loop.persistence.Circle;
import loop.persistence.CircleRepository;
import loop.persistence.Complaint;
import loop.persistence.ComplaintRepository;
import loop.persistence.Lesson;
import loop.persistence.LessonRepository;
import loop.persistence.MemberLink;
import loop.persistence.MemberLinkRepository;
import loop.persistence.OfferRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 【组员三·技能环邀请/交换流程】邀请、接受、拒绝、退出和教学确认（Spring Data JPA）。
 */
@Service
@Transactional
public class CircleService {

    private final CurrentUserService currentUserService;
    private final CircleRepository circles;
    private final MemberLinkRepository memberLinks;
    private final LessonRepository lessons;
    private final OfferRepository offers;
    private final ComplaintRepository complaints;
    private final MatchingService matchingService;
    private final CreditService creditService;
    private final ExpiryService expiryService;
    private final int inviteMinutes;

    public CircleService(
            CurrentUserService currentUserService,
            CircleRepository circles,
            MemberLinkRepository memberLinks,
            LessonRepository lessons,
            OfferRepository offers,
            ComplaintRepository complaints,
            MatchingService matchingService,
            CreditService creditService,
            ExpiryService expiryService,
            @Value("${loop.invite-minutes}") int inviteMinutes) {
        this.currentUserService = currentUserService;
        this.circles = circles;
        this.memberLinks = memberLinks;
        this.lessons = lessons;
        this.offers = offers;
        this.complaints = complaints;
        this.matchingService = matchingService;
        this.creditService = creditService;
        this.expiryService = expiryService;
        this.inviteMinutes = inviteMinutes;
    }

    /**
     * 邀请：服务端重新计算当前用户的合法匹配路径，要求 ids 与某条路径的需求编号序列完全一致。
     * 用 JPA 保存状态为“待确认”的 Circle，再按需求 id 升序用 JPQL 条件更新占用 offer，
     * 保存 MemberLink（发起人 accepted=1，其他人=0），并按环形路径为每个成员保存一条 Lesson。
     */
    public void invite(int initiator, String idsBody) {
        Checks.require(!currentUserService.isAdmin(initiator));
        expiryService.expire();
        String ids = idsBody == null ? "" : idsBody.strip();
        Checks.require(ids.length() <= 200);
        // 为什么邀请时又匹配一次？从看到推荐到点击邀请之间，需求可能已经下架。服务端按发起人重新查，再核对整条路径。
        // 逐行读：map 取出每条推荐的 path，内层 map 把需求编号转成字符串，equals 要求内容和顺序都一致。
        // 例如候选是 8,3,5，提交 3,8,5 也不会命中。findFirst 取第一个合格结果，没有就抛异常。
        List<OfferView> path = matchingService.match(initiator).stream()
                .map(MatchResult::path)
                .filter(candidate -> candidate.stream()
                        .map(offer -> "" + offer.id())
                        .toList()
                        .equals(Arrays.asList(ids.split(","))))
                .findFirst()
                .orElseThrow(IllegalArgumentException::new);

        // 先存环才能拿到数据库生成的编号，后面成员和课程都用它关联。截止时间是当前时间加配置中的分钟数。
        Circle circle = circles.saveAndFlush(
                new Circle("待确认", LocalDateTime.now().plusMinutes(inviteMinutes)));
        Integer circleId = circle.getId();
        // 追问：为什么用两个列表？假设教学顺序是 8→3→5→8，占用时统一按 3、5、8 更新，减少并发时互相等待的风险。
        // 排过序的 ordered 只用于占用和登记成员。生成课程还得按原 path，否则会把老师和学生配错。
        List<OfferView> ordered = path.stream()
                .sorted(Comparator.comparingInt(OfferView::id))
                .toList();
        for (OfferView offer : ordered) {
            // claim 在同一条更新语句里检查空闲并写入环编号。若别人抢先占用，更新行数为 0，require 抛出运行时异常。
            // 类上的 @Transactional 让本次邀请中的建环、占用、登记一起回滚，避免只占到一半需求。
            Checks.require(offers.claim(offer.id(), circleId) == 1);
            memberLinks.save(new MemberLink(
                    circleId,
                    offer.id(),
                    offer.uid(),
                    offer.uid() == initiator ? 1 : 0));
        }
        // 下标从 0 开始。三人时 (i + 1) % 3 依次得到 1、2、0，最后一位自然教回第一位。
        // 每轮新增一节课，当前人是教师，下一人是学生，课程内容取当前人能教的技能。
        for (int i = 0; i < path.size(); i++) {
            OfferView offer = path.get(i);
            lessons.save(new Lesson(
                    circleId,
                    offer.uid(),
                    path.get((i + 1) % path.size()).uid(),
                    offer.teach()));
        }
    }

    public void accept(int userId, int circleId) {
        Checks.require(!currentUserService.isAdmin(userId));
        respond(userId, circleId, "accept", null);
    }

    public void reject(int userId, int circleId) {
        respond(userId, circleId, "reject", null);
    }

    /** 退出原因写入 complaint.body，长度受该列限制。审核时通过作者与目标相同识别退出记录。 */
    public void exit(int userId, int circleId, String reason) {
        Checks.require(reason != null && !reason.isBlank() && reason.length() <= 200);
        respond(userId, circleId, "exit", reason.strip());
    }

    /**
     * 处理邀请答复：先用 JPA 悲观写锁读取 Circle 行。
     * accept 仅允许待确认且自己尚未答复；全部成员接受后状态改为进行中。
     * reject 仅允许待确认；exit 仅允许进行中，二者都会释放需求 cid；exit 还自动生成一条退出待核实举报。
     */
    private void respond(int userId, int circleId, String action, String reason) {
        expiryService.expire();
        // 先锁定这一个环，再校验成员身份和当前状态。这样同一个环的多个答复需要依次处理。
        // 发起人在邀请时 accepted 已设为 1。其余成员只有在待确认且本人尚未确认时才能接受或拒绝。
        Circle circle = circles.findByIdForUpdate(circleId)
                .orElseThrow(IllegalArgumentException::new);
        MemberLink link = memberLinks.findByCidAndUid(circleId, userId)
                .orElseThrow(IllegalArgumentException::new);
        int accepted = link.getAccepted();
        boolean exit = "exit".equals(action);
        Checks.require(exit
                ? "进行中".equals(circle.getState())
                : "待确认".equals(circle.getState()) && accepted == 0);
        if ("accept".equals(action)) {
            link.setAccepted(1);
            memberLinks.saveAndFlush(link);
            // 三人环起初有两人未确认。第一人接受后还剩 1，最后一人接受后剩 0，这时才进入进行中。
            if (memberLinks.countByCidAndAccepted(circleId, 0) == 0) {
                circle.setState("进行中");
                circles.save(circle);
            }
        } else {
            // 拒绝发生在待确认阶段，退出发生在进行中。两者都释放需求；退出还会生成一条待核实记录，由管理员判断是否扣分。
            circle.setState(exit ? "已终止" : "已拒绝");
            circles.save(circle);
            offers.releaseByCircleId(circleId);
            if (exit && !complaints.existsByCidAndAuthorAndTarget(circleId, userId, userId)) {
                complaints.save(new Complaint(circleId, userId, userId, reason));
            }
        }
    }

    /**
     * 学员确认已学：校验该课 student 是自己、技能环状态为进行中并悲观锁定环行；
     * 把 done 从 0 改成 1，通过 CreditService 给授课人加 1 分（流水 ref 防重）。
     * 若环内全部 Lesson 都完成，则技能环状态改为已完成；已完成任务和信用奖励保留。
     */
    public void completeLesson(int userId, int lessonId) {
        expiryService.expire();
        Lesson lesson = lessons.findById(lessonId).orElseThrow(IllegalArgumentException::new);
        // 谁能确认？只有这节课的学生。Integer 是对象，用 equals 比较编号的值。教师不能给自己点完成。
        Checks.require(Integer.valueOf(userId).equals(lesson.getStudent()));
        Circle circle = circles.findByIdForUpdate(lesson.getCid())
                .orElseThrow(IllegalArgumentException::new);
        Checks.require("进行中".equals(circle.getState()));
        Checks.require(Integer.valueOf(0).equals(lesson.getDone()));
        lesson.setDone(1);
        lessons.saveAndFlush(lesson);
        // 学生确认后给教师加分。每节课单独记账，最后一节完成才结束整环。
        // 对照上面的拒绝和退出分支，正常完成没有调用 releaseByCircleId，已完成的需求不会重新进入可用列表。
        creditService.changeScore(lesson.getTeacher(), 1, "教学完成", "lesson:" + lessonId);
        if (lessons.countByCidAndDone(lesson.getCid(), 0) == 0) {
            circle.setState("已完成");
            circles.save(circle);
        }
    }

    /** 当前用户参与的所有技能环，含状态、截止时间和待确认人数。 */
    public List<RingView> ringsFor(int userId) {
        return circles.findRingsForUser(userId);
    }

    /** 当前用户所在技能环的全部教学任务及已有评价。 */
    public List<TaskView> tasksFor(int userId) {
        return lessons.findTasksForUser(userId);
    }
}
