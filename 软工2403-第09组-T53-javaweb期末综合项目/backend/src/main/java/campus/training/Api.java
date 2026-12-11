package campus.training;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import jakarta.validation.ConstraintViolationException;

public final class Api {
    private Api() {}
    public record Result<T>(String code, String message, T data) {
        public static <T> Result<T> ok(T data) { return new Result<>("OK", "成功", data); }
    }
    public static class Failure extends RuntimeException {
        final HttpStatus status;
        final String code;
        public Failure(HttpStatus status, String code, String message) {
            super(message);
            this.status = status;
            this.code = code;
        }
    }
    public static Failure missing(String item) { return new Failure(HttpStatus.NOT_FOUND, "NOT_FOUND", item + "不存在"); }
    public static Failure forbidden() { return new Failure(HttpStatus.FORBIDDEN, "FORBIDDEN", "没有权限执行此操作"); }
    public static Failure unauthorized() { return new Failure(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "请重新登录或检查账号密码"); }
    public static Failure conflict(String message) { return new Failure(HttpStatus.CONFLICT, "CONFLICT", message); }
    public static Failure invalid(String message) { return new Failure(HttpStatus.BAD_REQUEST, "BAD_REQUEST", message); }
}

@RestControllerAdvice
class ApiErrors {
    private static final Logger log = LoggerFactory.getLogger(ApiErrors.class);

    @ExceptionHandler(Api.Failure.class)
    ResponseEntity<Api.Result<Void>> business(Api.Failure error) {
        log.warn("api rejected status={} code={} message={}", error.status.value(), error.code, error.getMessage());
        return ResponseEntity.status(error.status).body(new Api.Result<>(error.code, error.getMessage(), null));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Api.Result<Void>> validation(MethodArgumentNotValidException error) {
        var field = error.getBindingResult().getFieldError();
        return business(Api.invalid(field == null ? "请检查输入" : "请检查字段 " + field.getField()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
                       HandlerMethodValidationException.class, ConstraintViolationException.class})
    ResponseEntity<Api.Result<Void>> badInput() {
        return business(Api.invalid("请求格式或参数无效"));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    ResponseEntity<Api.Result<Void>> duplicate() {
        return business(Api.conflict("此记录已存在，请刷新页面"));
    }

    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    ResponseEntity<Api.Result<Void>> notFound() { return business(Api.missing("页面或接口")); }

    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    ResponseEntity<Api.Result<Void>> unsupported() {
        return ResponseEntity.status(405).body(new Api.Result<>("METHOD_NOT_ALLOWED", "请求方法不受支持", null));
    }

    @ExceptionHandler(org.springframework.web.bind.MissingServletRequestParameterException.class)
    ResponseEntity<Api.Result<Void>> missingParameter() {
        return business(Api.invalid("缺少必需的请求参数"));
    }

    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
    ResponseEntity<Api.Result<Void>> mediaType() {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(new Api.Result<>("UNSUPPORTED_MEDIA_TYPE", "请求体格式不受支持，请使用 application/json", null));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Api.Result<Void>> unexpected(Exception error) {
        log.error("Unhandled API failure", error);
        return ResponseEntity.internalServerError().body(new Api.Result<>("INTERNAL_ERROR", "系统暂时不可用", null));
    }
}
