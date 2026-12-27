package loop.common;

/**
 * 【组员一·系统集成】公共业务断言工具，多个模块共用。
 */
public final class Checks {

    private Checks() {
    }

    /**
     * 条件不成立时抛出 IllegalArgumentException；各 Service 的 @Transactional 会因此回滚，
     * GlobalExceptionHandler 再把异常统一转换为 HTTP 400。
     */
    public static void require(boolean condition) {
        if (!condition) {
            throw new IllegalArgumentException();
        }
    }
}
