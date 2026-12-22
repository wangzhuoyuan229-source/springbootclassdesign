package loop;

import java.util.*;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.*;
import org.springframework.cache.annotation.*;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.annotation.TableId;

@SpringBootApplication
@EnableCaching
@Controller
public class App {
    static final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder();
    public static void main(String[] args){SpringApplication.run(App.class,args);}
    @Bean BCryptPasswordEncoder passwordEncoder(){return encoder;}
    @Bean SecurityFilterChain chain(HttpSecurity h)throws Exception{
        return h.authorizeHttpRequests(a->a.requestMatchers("/join","/login","/style.css","/error").permitAll().anyRequest().authenticated())
            .formLogin(f->f.loginPage("/login").defaultSuccessUrl("/",true)).build();
    }
    @Bean UserDetailsService accounts(JdbcTemplate db){
        return name->db.query("select * from person where name=? and active=1",(r,i)->
            User.withUsername(r.getString("name")).password(r.getString("pw")).roles(r.getBoolean("admin")?"ADMIN":"USER").build(),name)
            .stream().findFirst().orElseThrow(()->new UsernameNotFoundException("账号不可用"));
    }
    @GetMapping("/login") String login(){return "login";}
    @GetMapping("/") String home(){return "index";}
    @org.springframework.beans.factory.annotation.Autowired JdbcTemplate db;
    @PostMapping("/join") String register(String username,String password){
        if(username.matches("[\\p{L}0-9_]{2,24}") && password.length()>=8 && password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72){
            if(db.update("insert ignore into person(name,pw) values(?,?)",username,encoder.encode(password))==1)
                return "redirect:/login?joined";
        }
        return "redirect:/login?invalid";
    }
}
class Skill implements java.io.Serializable {
    @TableId public Integer id;
    public String title;
}
@Mapper interface Skills extends BaseMapper<Skill>{}
@Service class Catalog {
    final Skills skills;
    Catalog(Skills s){skills=s;}
    @Cacheable("catalog") public List<Skill> list(){
        System.out.println("技能分类缓存未命中，查询 MySQL");
        return skills.selectList(null);
    }
    @CacheEvict(value="catalog",allEntries=true) public void save(int id,String title){
        Skill s=new Skill();s.title=title;
        if(id==0) skills.insert(s);
        else {s.id=id;skills.updateById(s);}
    }
}
