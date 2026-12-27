package loop.auth;

import java.nio.charset.StandardCharsets;
import loop.persistence.Person;
import loop.persistence.PersonRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 【组员二·用户注册】注册校验与 BCrypt 摘要写入（Spring Data JPA）。
 */
@Service
public class RegistrationService {

    private final PersonRepository people;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(PersonRepository people, PasswordEncoder passwordEncoder) {
        this.people = people;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * @return true 表示保存了新账号；格式不符或用户名已存在返回 false。
     */
    public boolean register(String username, String password) {
        // 
        // 
        //  会短路。格式不合法时左边已经为真，不再访问数据库。格式合法才继续查重。
        if (!isValid(username, password) || people.existsByName(username)) {
            return false;
        }
        try {
            // 新 Person 显式带 score=80、active=1、admin=0；name 的唯一约束负责并发重名兜底。
            // 两个人同时注册同名账号时，可能都通过先前的查询。最终由 person.name 的 UNIQUE 限制重复。
            // flush 让 SQL 在这里发往数据库，便于在当前 try 中捕获冲突。flush 和事务提交是两个概念。
            people.saveAndFlush(new Person(username, passwordEncoder.encode(password)));
            return true;
        } catch (DataIntegrityViolationException duplicateName) {
            // 两个请求同时注册同一用户名时，数据库唯一约束会让其中一个失败。
            return false;
        }
    }

    /**
     * 用户名：2～24 位 Unicode 字母（包含中文）、数字或下划线。
     * 密码：至少 8 个字符，且 UTF-8 字节数不超过 72（BCrypt 输入上限）。
     */
    static boolean isValid(String username, String password) {
        // 正则中的字母类别包含汉字，另允许数字和下划线，整体长度为 2 到 24。
        // 密码下限按 Java 字符串长度判断，上限按 UTF-8 字节数判断。例如 25 个常用汉字通常占 75 字节，会超过上限。
        return username != null
                && password != null
                && username.matches("[\\p{L}0-9_]{2,24}")
                && password.length() >= 8
                && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
