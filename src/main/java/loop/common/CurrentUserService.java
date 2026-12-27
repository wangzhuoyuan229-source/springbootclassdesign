package loop.common;

import java.security.Principal;
import loop.persistence.Person;
import loop.persistence.PersonRepository;
import org.springframework.stereotype.Service;

/**
 * 【组员一·系统集成】各业务模块共用的当前用户查询服务（Spring Data JPA）。
 *
 * <p>用户身份来自 Spring Security 的 Principal，而不是前端传入的 uid；
 * 查询要求 active=1，保证被停用的账号即使保留旧 Session 也不能继续操作。</p>
 */
@Service
public class CurrentUserService {

    private final PersonRepository people;

    public CurrentUserService(PersonRepository people) {
        this.people = people;
    }

    public int requireUserId(Principal principal) {
        // Principal 是框架提供的当前登录身份。即使浏览器提交了别人的编号，操作人仍按登录名查出。
        // 再次要求 active=1，已登录后被停用的用户也无法通过这里的检查。
        return people.findByNameAndActive(principal.getName(), 1)
                .map(Person::getId)
                .orElseThrow(IllegalArgumentException::new);
    }

    public boolean isAdmin(int userId) {
        Person person = people.findById(userId).orElseThrow(IllegalArgumentException::new);
        return Integer.valueOf(1).equals(person.getAdmin());
    }
}
