package loop.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RegistrationServiceTest {

    // 【组员四·测试讲解｜组员二·注册】@Test 标出 JUnit 要执行的方法。先讲合法输入，再指出下面覆盖的非法用户名和密码长度边界。
    // 这里验证的是格式判断。重名写库、表单登录和会话保持还要通过接口或页面另行验证。
    @Test
    void acceptsChineseLettersDigitsAndUnderscore() {
        assertTrue(RegistrationService.isValid("小王_1", "12345678"));
        assertTrue(RegistrationService.isValid("a".repeat(24), "a".repeat(72)));
        assertTrue(RegistrationService.isValid("ab", "你".repeat(24))); // 24 个中文字符 = 72 字节
    }

    @Test
    void rejectsInvalidUsername() {
        assertFalse(RegistrationService.isValid("a", "12345678"));
        assertFalse(RegistrationService.isValid("a".repeat(25), "12345678"));
        assertFalse(RegistrationService.isValid("bad-name", "12345678"));
        assertFalse(RegistrationService.isValid("空格 不允许", "12345678"));
        assertFalse(RegistrationService.isValid(null, "12345678"));
    }

    @Test
    void rejectsPasswordShorterThanEightCharactersOrLongerThan72Utf8Bytes() {
        assertFalse(RegistrationService.isValid("valid_name", "1234567"));
        assertFalse(RegistrationService.isValid("valid_name", "a".repeat(73)));
        assertFalse(RegistrationService.isValid("valid_name", "你".repeat(25))); // 75 字节，超过 BCrypt 输入上限
        assertFalse(RegistrationService.isValid("valid_name", null));
    }
}
