package vn.rikkei.cinemabox.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import vn.rikkei.cinemabox.booking.NotEnoughSeatsException;
import vn.rikkei.cinemabox.payment.PaymentFailedException;
import vn.rikkei.cinemabox.customer.DuplicateEmailException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 404 - Không tìm thấy dữ liệu
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex,
                                                   HttpServletRequest req) {
        return build(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage(), req, List.of());
    }

    // 404 - Không tồn tại endpoint
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleNoEndpoint(
            NoResourceFoundException ex,
            HttpServletRequest req) {
        return build(
                HttpStatus.NOT_FOUND,
                "NOT_FOUND",
                "Không có endpoint " + req.getRequestURI(),
                req,
                List.of()
        );
    }

    // 405 - HTTP method không được hỗ trợ
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleMethod(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest req) {

        return build(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", ex.getMessage(),
                req,
                List.of()
        );
    }

    // 400 - Validation dữ liệu request body
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest req) {

        List<ApiError.FieldViolation> details =
                ex.getBindingResult()
                        .getFieldErrors()
                        .stream()
                        .map(error -> new ApiError.FieldViolation(
                                error.getField(),
                                error.getDefaultMessage()
                        ))
                        .toList();

        return build(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                "Dữ liệu đầu vào không hợp lệ",
                req,
                details
        );
    }

    // 409 - Email khách hàng đã tồn tại
    @ExceptionHandler(DuplicateEmailException.class)
    public ResponseEntity<ApiError> handleDuplicateEmail(
            DuplicateEmailException ex,
            HttpServletRequest req) {
        return build(HttpStatus.CONFLICT, "CONFLICT", ex.getMessage(), req, List.of());
    }

    // 409 - Vi phạm ràng buộc database
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(
            DataIntegrityViolationException ex,
            HttpServletRequest req) {

        return build(
                HttpStatus.CONFLICT,
                "CONFLICT",
                "Dữ liệu vi phạm ràng buộc trong cơ sở dữ liệu",
                req,
                List.of()
        );
    }

    // 400 - JSON sai cú pháp hoặc không đúng kiểu dữ liệu
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleInvalidJson(HttpMessageNotReadableException ex,
            HttpServletRequest req) {
        return build(
                HttpStatus.BAD_REQUEST,
                "BAD_REQUEST",
                "JSON không hợp lệ hoặc dữ liệu không đúng định dạng",
                req,
                List.of()
        );
    }

    // 400 - Tham số request không hợp lệ
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException ex,
            HttpServletRequest req) {
        return build(
                HttpStatus.BAD_REQUEST,
                "BAD_REQUEST",
                "Tham số request không hợp lệ",
                req,
                List.of()
        );
    }

    // 400 - Page âm hoặc size ngoài phạm vi
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest req) {
        return build(HttpStatus.BAD_REQUEST, "BAD_REQUEST", ex.getMessage(), req, List.of());
    }

    // 500 - Lưới an toàn cho lỗi chưa được xử lý
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleOther(Exception ex, HttpServletRequest req) {
        log.error("Lỗi chưa xử lý tại {}", req.getRequestURI(), ex);
        return build(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR",
                "Lỗi hệ thống",
                req,
                List.of()
        );
    }

    // 400 - Tham số không đúng kiểu dữ liệu
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
            HttpServletRequest req) {
        return build(HttpStatus.BAD_REQUEST, "BAD_REQUEST",
                "Tham số " + ex.getName() + " không đúng định dạng", req, List.of()
        );
    }


    // 409 - Không đủ ghế
    @ExceptionHandler(NotEnoughSeatsException.class)
    public ResponseEntity<ApiError> handleNotEnoughSeats(
            NotEnoughSeatsException ex,
            HttpServletRequest req) {
        return build(HttpStatus.CONFLICT, "NOT_ENOUGH_SEATS", ex.getMessage(), req, List.of());
    }

    // 402 - Thanh toán thất bại
    @ExceptionHandler(PaymentFailedException.class)
    public ResponseEntity<ApiError> handlePaymentFailed(
            PaymentFailedException ex,
            HttpServletRequest req) {
        return build(HttpStatus.PAYMENT_REQUIRED,"PAYMENT_FAILED",ex.getMessage(),req, List.of());
    }

    // Phương thức dùng chung để tạo ApiError
    protected ResponseEntity<ApiError> build(HttpStatus status, String error,
            String message, HttpServletRequest req, List<ApiError.FieldViolation> details) {
        ApiError body = ApiError.of(status.value(), error, message, req.getRequestURI(),
                details
        );

        return ResponseEntity.status(status).body(body);
    }
}
