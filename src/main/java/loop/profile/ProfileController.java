package loop.profile;

import java.security.Principal;
import loop.common.CurrentUserService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 【组员二·个人信息管理】头像上传接口。
 */
@RestController
public class ProfileController {

    private final ProfileService profileService;
    private final CurrentUserService currentUserService;

    public ProfileController(ProfileService profileService, CurrentUserService currentUserService) {
        this.profileService = profileService;
        this.currentUserService = currentUserService;
    }

    /**
     * 前端以 multipart 的 file 字段上传图片。修改目标由登录身份决定，不接收前端 uid。
     */
    // 【组员二】MultipartFile 是框架对上传文件的封装。这里的 file 要与 profile.js 文件输入框的 name 一致，头像归属从登录身份确定。
    @PostMapping("/avatar")
    public void avatar(Principal principal, @RequestParam("file") MultipartFile file) throws Exception {
        profileService.updateAvatar(currentUserService.requireUserId(principal), file);
    }
}
