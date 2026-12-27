package loop.profile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import loop.common.Checks;
import loop.persistence.Person;
import loop.persistence.PersonRepository;
import loop.persistence.ReviewRepository;
import loop.review.ReviewView;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 【组员二·个人信息管理】个人主页数据查询和头像更新（Spring Data JPA）。
 */
@Service
public class ProfileService {

    private final PersonRepository people;
    private final ReviewRepository reviews;

    public ProfileService(PersonRepository people, ReviewRepository reviews) {
        this.people = people;
        this.reviews = reviews;
    }

    /**
     * 个人主页展示的公开字段：只读 Person 实体并转换为 PersonView，不暴露密码摘要 pw。
     * rating 由 review.stars 按教师求平均保留一位小数；没有评价时为 null。
     */
    public List<PersonView> people() {
        Map<Integer, List<Integer>> starsByTeacher = new HashMap<>();
        for (ReviewView review : reviews.findAllViews()) {
            if (review.stars() != null) {
                // 把教师编号当作分组依据。第一次遇到某位教师就新建列表，以后把他的星级追加进去。
                // 例如两次评价 4 星和 5 星得到 4.5；无人评价时保留 null。这个平均值与完成课程获得的信用分分开计算。
                starsByTeacher.computeIfAbsent(review.teacher(), key -> new ArrayList<>())
                        .add(review.stars());
            }
        }
        List<PersonView> result = new ArrayList<>();
        for (Person person : people.findAll(Sort.by(Sort.Direction.ASC, "id"))) {
            List<Integer> stars = starsByTeacher.get(person.getId());
            Double rating = null;
            if (stars != null && !stars.isEmpty()) {
                double average = stars.stream().collect(Collectors.averagingInt(Integer::intValue));
                rating = Math.round(average * 10.0) / 10.0;
            }
            result.add(new PersonView(
                    person.getId(),
                    person.getName(),
                    person.getScore(),
                    person.getActive(),
                    person.getAvatar(),
                    rating));
        }
        return result;
    }

    /**
     * 上传头像：要求超过 4 字节，PNG 首字节为 0x89（有符号 byte 即 137），其余按 JPEG；
     * 转 Base64 data URL 存入 person.avatar。大小上限 1MB 由 application.yml 的 multipart 配置控制。
     */
    public void updateAvatar(int userId, MultipartFile file) throws IOException {
        byte[] bytes = file.getBytes();
        Checks.require(bytes.length > 4);
        // 头像转成 Base64 文本后拼成可直接放入图片 src 的地址。当前只用首字节推测类型，不能据此保证文件真是有效图片。
        String type = bytes[0] == (byte) 137 ? "png" : "jpeg";
        Person person = people.findById(userId).orElseThrow(IllegalArgumentException::new);
        person.setAvatar("data:image/" + type + ";base64," + Base64.getEncoder().encodeToString(bytes));
        people.save(person);
    }
}
