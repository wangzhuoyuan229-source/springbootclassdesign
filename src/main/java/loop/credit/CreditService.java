package loop.credit;

import java.util.List;
import loop.persistence.LedgerEntry;
import loop.persistence.LedgerRepository;
import loop.persistence.Person;
import loop.persistence.PersonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 【组员三·信用评分】信用分变动与信用流水查询（Spring Data JPA）。
 */
@Service
@Transactional
public class CreditService {

    private final PersonRepository people;
    private final LedgerRepository ledger;

    public CreditService(PersonRepository people, LedgerRepository ledger) {
        this.people = people;
        this.ledger = ledger;
    }

    /**
     * 修改用户信用分并记流水：先用 JPA 悲观写锁（SELECT ... FOR UPDATE）锁定 person 行，分数限制在 0～100。
     * ledger.ref 唯一约束防重：教学完成用 lesson:任务id，举报处理用 report:技能环id:被举报人id。
     * 流水记录实际分差 after-before；例如原分 100 再 +1，实际增加为 0。
     */
    public void changeScore(int userId, int change, String reason, String ref) {
        // 同一个人可能连续获得两笔积分。先锁住他的记录再读分数，让后一笔基于前一笔更新后的分数计算。
        Person person = people.findByIdForUpdate(userId).orElseThrow(IllegalArgumentException::new);
        int before = person.getScore();
        // 例：原来 3 分，审核要扣 5 分。先算出 -2，再限制到 0 至 100，最后是 0 分。
        // 流水记录 after - before，即实际扣了 3 分。ref 是业务事件的唯一标识，同一节课重复记账会触发唯一约束。
        int after = Math.max(0, Math.min(100, before + change));
        ledger.saveAndFlush(new LedgerEntry(userId, after - before, reason, ref));
        person.setScore(after);
        people.save(person);
    }

    /**
     * 普通用户只能看自己的流水，管理员可看全部；按流水 id 倒序。
     */
    public List<LedgerEntry> history(int userId, boolean admin) {
        return admin
                ? ledger.findAllByOrderByIdDesc()
                : ledger.findByUidOrderByIdDesc(userId);
    }
}
