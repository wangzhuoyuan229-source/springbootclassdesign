package loop.auth;

import loop.persistence.Person;
import loop.persistence.PersonRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * 【组员二·登录认证】登录时由 Spring Security 调用的账号查询服务（Spring Data JPA）。
 *
 * <p>只查询 active=1 的账号，并把 admin 字段映射为 ADMIN/USER 角色；
 * 返回的 User 中存放 BCrypt 摘要，框架自动用 PasswordEncoder 比对密码。</p>
 */
@Service
public class AccountService implements UserDetailsService {

    private final PersonRepository people;

    public AccountService(PersonRepository people) {
        this.people = people;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 登录时框架回调这个方法。仓库按用户名和启用状态查询，找不到就抛异常；找到后返回供框架核验的账号信息。
        Person person = people.findByNameAndActive(username, 1)
                .orElseThrow(() -> new UsernameNotFoundException("账号不可用"));
        return User.withUsername(person.getName())
                .password(person.getPw())
                .roles(Integer.valueOf(1).equals(person.getAdmin()) ? "ADMIN" : "USER")
                .build();
    }
}
