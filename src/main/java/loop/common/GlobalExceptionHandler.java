package loop.common;

import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 【组员一·系统集成】统一异常出口。
 *
 * <p>把业务校验失败（IllegalArgumentException）和数据库访问异常转换成固定提示，
 * 不向前端暴露 SQL、堆栈等内部细节。原有各控制器的处理语义保持一致。</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 追问：按钮点了为什么只提示操作失败？这两类异常统一映射为 400，前端 core.js 的 send 再处理响应。
    // 同一个状态码可能来自输入校验，也可能来自数据库约束，定位时要结合具体操作和失败条件。
    @ExceptionHandler({IllegalArgumentException.class, DataAccessException.class})
    public ResponseEntity<String> invalid() {
        return ResponseEntity.badRequest().body("请检查输入、权限或最新状态，操作未完成");
    }
}
