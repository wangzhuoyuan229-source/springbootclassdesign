package loop;

import java.util.*;
import java.security.Principal;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.*;
import org.springframework.dao.DataAccessException;

@RestController
public class Exchange {
    final JdbcTemplate db;
    final Catalog catalog;
    @Value("${loop.average-weight}") double weight;
    @Value("${loop.invite-minutes}") int minutes;
    Exchange(JdbcTemplate db,Catalog catalog){this.db=db;this.catalog=catalog;}
    void check(boolean ok){if(!ok)throw new IllegalArgumentException();}
    int num(String sql,Object... a){return db.queryForObject(sql,Integer.class,a);}
    int user(Principal p){return num("select id from person where active=1 and name=?",p.getName());}
    boolean admin(int u){return num("select admin from person where id=?",u)==1;}
    @ExceptionHandler({IllegalArgumentException.class,DataAccessException.class})
    ResponseEntity<String> invalid(){return ResponseEntity.badRequest().body("请检查输入、权限或最新状态，操作未完成");}

    record Offer(int id,int uid,int teach,int learn,String name,int score,String note){}
    List<Offer> available(){
        return db.query("select o.*,p.name,p.score from offer o join person p on p.id=o.uid where o.visible=1 and p.active=1 and o.cid is null order by o.id desc",
          (r,i)->new Offer(r.getInt("id"),r.getInt("uid"),r.getInt("give_id"),r.getInt("want_id"),r.getString("name"),r.getInt("score"),r.getString("note")));
    }
    record Match(List<Offer> path,double points){}
    List<Match> match(int me){
        List<Offer> offers=available();
        List<Match> result=new ArrayList<>();
        for(var a:offers)if(a.uid==me)
            for(var b:offers)if(b.uid!=me && a.teach==b.learn){
                if(b.teach==a.learn)result.add(new Match(List.of(a,b),b.score));
                else for(var c:offers)if(c.uid!=me && c.uid!=b.uid && b.teach==c.learn && c.teach==a.learn){
                    double points=weight*(b.score+c.score)/2+(1-weight)*Math.min(b.score,c.score);
                    result.add(new Match(List.of(a,b,c),Math.round(points*10)/10.0));
                }
            }
        result.sort(Comparator.comparingDouble(Match::points).reversed());
        return result;
    }
    void expire(){
        db.update("update circle set state='已超时' where state='待确认' and deadline<=now()");
        db.update("update offer o join circle c on o.cid=c.id set o.cid=null where c.state='已超时'");
    }
    @GetMapping("/data") @Transactional
    public Map<String,Object> data(Principal p){
        expire();
        int u=user(p);
        Map<String,Object> m=new HashMap<>();
        m.put("me",u);m.put("admin",admin(u));m.put("skills",catalog.list());
        m.put("offers",available());m.put("matches",match(u));
        m.put("people",db.queryForList("select id,name,score,active,avatar,(select round(avg(stars),1) from lesson join review on lid=lesson.id where teacher=person.id) rating from person"));
        String mine=" in(select cid from member_link where uid=?)";
        m.put("rings",db.queryForList("select c.id,state,deadline,accepted,(select count(*) from member_link where cid=c.id and accepted=0) pending from circle c join member_link m on c.id=m.cid where uid=? order by c.id desc",u));
        m.put("tasks",db.queryForList("select l.*,r.stars,r.body from lesson l left join review r on l.id=r.lid where cid"+mine,u));
        m.put("history",db.queryForList("select * from ledger "+(admin(u)?"":"where uid="+u)+" order by id desc"));
        m.put("reviews",db.queryForList("select teacher,stars,body from lesson join review on lid=lesson.id"));
        if(admin(u)){
            m.put("count",num("select count(*) from circle"));
            m.put("reports",db.queryForList("select * from complaint order by id desc"));
        }
        return m;
    }
    void invite(int u,String ids){
        var path=match(u).stream().map(Match::path).filter(x->x.stream().map(o->""+o.id).toList().equals(Arrays.asList(ids.split(",")))).findFirst().orElseThrow(IllegalArgumentException::new);
        db.update("insert into circle(state,deadline) values('待确认',date_add(now(),interval ? minute))",minutes);
        int c=num("select last_insert_id()");
        for(var o:path.stream().sorted(Comparator.comparingInt(Offer::id)).toList()){
            check(db.update("update offer set cid=? where id=? and cid is null and visible=1",c,o.id)==1);
            db.update("insert into member_link values(?,?,?,?)",c,o.id,o.uid,o.uid==u);
        }
        for(int i=0;i<path.size();i++){
            Offer o=path.get(i);
            db.update("insert into lesson(cid,teacher,student,sid) values(?,?,?,?)",c,o.uid,path.get((i+1)%path.size()).uid,o.teach);
        }
    }
    void points(int u,int change,String why,String ref){
        int before=num("select score from person where id=? for update",u);
        int after=Math.max(0,Math.min(100,before+change));
        db.update("insert into ledger(uid,delta,reason,ref) values(?,?,?,?)",u,after-before,why,ref);
        db.update("update person set score=? where id=?",after,u);
    }
    @PostMapping("/avatar")
    public void avatar(Principal p,@RequestParam("file") MultipartFile file)throws Exception{
        byte[] bytes=file.getBytes();
        check(bytes.length>4);
        String type=bytes[0]==(byte)137?"png":"jpeg";
        db.update("update person set avatar=? where id=?","data:image/"+type+";base64,"+Base64.getEncoder().encodeToString(bytes),user(p));
    }
    @PostMapping("/act") @Transactional
    public void act(Principal p,@RequestParam String op,@RequestParam(defaultValue="0") int id,
      @RequestParam(defaultValue="0") int n,@RequestParam(defaultValue="") String body){
        int u=user(p);boolean manager=admin(u);body=body.strip();
        check(body.length()<=200);
        expire();
        switch(op){
            case "skill" -> {check(manager&&!body.isBlank()&&body.length()<=32);catalog.save(id,body);}
            case "toggle" -> {check(manager&&id!=u);db.update("update person set active=1-active where id=? and admin=0",id);}
            case "post" -> {
                check(id!=n&&body.length()<=160&&num("select count(*) from skill where id in (?,?)",id,n)==2);
                db.update("insert into offer(uid,give_id,want_id,note) values(?,?,?,?)",u,id,n,body);
            }
            case "hide" -> check(db.update("update offer set visible=0 where id=? and cid is null and (uid=? or ?)",id,u,manager)==1);
            case "invite" -> invite(u,body);
            case "accept","reject","exit" -> {
                String state=db.queryForObject("select state from circle where id=? for update",String.class,id);
                int accepted=num("select accepted from member_link where uid=? and cid=?",u,id);
                boolean exit=op.equals("exit");
                check(exit?"进行中".equals(state):"待确认".equals(state)&&accepted==0);
                if(op.equals("accept")){
                    db.update("update member_link set accepted=1 where uid=? and cid=?",u,id);
                    if(num("select count(*) from member_link where cid=? and accepted=0",id)==0)
                        db.update("update circle set state='进行中' where id=?",id);
                }else{
                    db.update("update circle set state=? where id=?",exit?"已终止":"已拒绝",id);
                    db.update("update offer set cid=null where cid=?",id);
                    if(exit)db.update("insert ignore into complaint(cid,author,target,body) values(?,?,?,'退出待核实')",id,u,u);
                }
            }
            case "done" -> {
                int c=num("select cid from lesson where id=? and student=?",id,u);
                check(num("select id from circle where id=? and state='进行中' for update",c)==c);
                check(db.update("update lesson set done=1 where id=? and done=0",id)==1);
                points(num("select teacher from lesson where id=?",id),1,"教学完成","lesson:"+id);
                if(num("select count(*) from lesson where cid=? and done=0",c)==0)
                    db.update("update circle set state='已完成' where id=?",c);
            }
            case "review" -> {
                check(n>=1&&n<=5&&!body.isBlank());
                check(db.update("insert into review select l.id,?,? from lesson l join circle c on c.id=l.cid where l.id=? and student=? and done=1 and c.state in ('已完成','已终止')",n,body,id,u)==1);
            }
            case "report" -> {
                check(num("select count(*) from ledger where ref=?","report:"+id+":"+n)==0);
                check(n!=u&&!body.isBlank()&&num("select count(*) from member_link where cid=? and uid in (?,?)",id,n,u)==2);
                db.update("insert into complaint(cid,author,target,body) values(?,?,?,?)",id,u,n,body);
            }
            case "audit" -> {
                check(manager&&(n==0||n==5||n==10));
                int c=num("select cid from complaint where id=? and decision='待审核' for update",id);
                int target=num("select target from complaint where id=?",id);
                if(n==10)check(num("select count(*) from complaint where cid=? and author=target and target=?",c,target)==0);
                if(n==5)check(num("select count(*) from complaint where cid=? and author=target and target=?",c,target)>0);
                if(n>0)points(target,-n,n==5?"无故退出":"违规","report:"+c+":"+target);
                db.update("update complaint set decision=? where cid=? and target=? and decision='待审核'",n==0?"驳回":"扣 "+n+" 分",c,target);
            }
            default -> throw new IllegalArgumentException();
        }
    }
}
