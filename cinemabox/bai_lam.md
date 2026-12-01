# Bài làm CinemaBox – Database + Backend

Họ tên: Lê Hoàng Xuân Vinh
Mã sinh viên: PTIT-HN-227
Lớp: HN-KS24-CNTT3

## Pha 1

- [x] I1 
- [x] I2 
- [x] I3  
- [x] Endpoint GET /api/movies/{id}/showtimes
- [x] F1  
- [x] F2  
- [x] F3 
- [x] API khách hàng (tạo, xem, danh sách, validate, lỗi)

**Ghi chú:**

- Đã thực thi thành công 3 câu SQL Intern và 3 câu SQL Fresher.
- Showtime API đã kiểm thử thành công trường hợp tìm thấy và không tìm thấy suất chiếu.
- Customer API đã kiểm thử thành công tạo khách hàng hợp lệ, dữ liệu không hợp lệ, email trùng, xem theo ID và phân trang.
- Build Project và khởi động ứng dụng thành công.

## Pha 2

### 1. Cách bạn chống bán vượt số ghế khi nhiều người đặt cùng lúc

Em sử dụng cơ chế khóa bi quan (`PESSIMISTIC_WRITE`) tại phương thức `findByIdWithLock()` trong `ShowtimeRepository`.

Khi đặt vé, `BookingService.create()` chạy trong transaction và khóa bản ghi suất chiếu trước khi kiểm tra số ghế. Các yêu cầu đồng thời phải chờ nhau, do đó yêu cầu tiếp theo sẽ kiểm tra số ghế sau khi transaction trước hoàn tất.

Em đã kiểm chứng bằng JUnit 5 trong `BookingConcurrencyTest`. Hai yêu cầu đồng thời, mỗi yêu cầu đặt 5 vé trong khi suất chiếu chỉ còn 8 ghế. Kết quả: một yêu cầu thành công, một yêu cầu nhận `NOT_ENOUGH_SEATS`, còn 3 ghế và không xảy ra bán vượt số ghế.

### 2. Cách bạn hoàn tác khi thanh toán lỗi

Em sử dụng `@Transactional` tại phương thức `BookingService.create()` để quản lý transaction cơ sở dữ liệu.

Quy trình xử lý:
1. Kiểm tra khách hàng và khóa suất chiếu.
2. Kiểm tra số ghế còn lại.
3. Tính tổng tiền và gọi `PaymentGateway.charge()`.
4. Nếu thanh toán thành công, cập nhật số ghế và lưu booking với trạng thái `CONFIRMED`, đồng thời lưu `payment_ref`.
5. Nếu `PaymentGateway` ném `PaymentFailedException`, ngoại lệ được truyền ra ngoài transaction, khiến transaction cơ sở dữ liệu rollback.

Em đã kiểm thử bằng Postman với khách hàng STANDARD, đặt 9 vé có tổng tiền 1.080.000 đồng. Kết quả nhận HTTP 402 với mã `PAYMENT_FAILED`; số ghế không thay đổi và không phát sinh booking CONFIRMED mới từ yêu cầu thất bại.


### 3. Test bạn đã viết

**Lớp kiểm thử:** `BookingConcurrencyTest`

**Test method:** `shouldNotOversellWhenTwoRequestsArriveAtSameTime()`

**Nội dung kiểm tra:**
- Tạo hai luồng thực thi đặt vé đồng thời.
- Mỗi luồng yêu cầu đặt 5 vé cho suất chiếu ID 7.
- Kiểm tra chỉ có một yêu cầu thành công.
- Kiểm tra yêu cầu còn lại bị từ chối vì không đủ ghế.
- Kiểm tra số ghế còn lại bằng 3.
- Kiểm tra tổng số vé được xác nhận từ hai yêu cầu chỉ bằng 5.
- Kiểm tra số ghế không âm.

**Kiểm thử API thủ công bằng Postman:**

| Trường hợp                    | Kết quả                          |
|-------------------------------|----------------------------------|
| Đặt vé GOLD thành công        | HTTP 201, tổng tiền 216.000 đồng |
| Thanh toán thất bại           | HTTP 402, PAYMENT_FAILED         |
| Không đủ ghế                  | HTTP 409, NOT_ENOUGH_SEATS       |
| Số lượng vé bằng 0            | HTTP 400, VALIDATION_FAILED      |
| Khách hàng không tồn tại      | HTTP 404, NOT_FOUND              |
| Suất chiếu không tồn tại      | HTTP 404, NOT_FOUND              |
| Đặt vé STANDARD thành công    | HTTP 201, tổng tiền 240.000 đồng |
| Kiểm tra tính toàn vẹn số ghế | Kết quả đúng mong đợi            |


### 4. Nhật ký dùng AI

| #  | Bạn hỏi AI điều gì                                      | AI gợi ý gì                                                                                        | Bạn giữ / sửa / bỏ, vì sao                                                                                         |
|----|---------------------------------------------------------|----------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------|
| 1  | Cách bổ sung constraint cho `schema.sql`                | Bổ sung CHECK để số ghế không âm, số lượng vé từ 1 đến 10 và booking CONFIRMED phải có payment_ref | Giữ. Các constraint phù hợp với quy tắc nghiệp vụ và đã Build Project, khởi động ứng dụng thành công.              |
| 2  | Cách tính giá vé cho khách GOLD                         | Tính số tiền phải trả bằng `Math.multiplyExact(baseAmount, 9L) / 10L`                              | Giữ. Công thức tính đúng 90% giá vé và làm tròn xuống bằng phép chia số nguyên.                                    |
| 3  | Cách chống bán vượt số ghế khi nhiều người đặt cùng lúc | Sử dụng `PESSIMISTIC_WRITE`, `@Transactional` và kiểm thử hai luồng đồng thời bằng JUnit 5         | Giữ và kiểm chứng. `BookingConcurrencyTest` chạy thành công, chỉ một yêu cầu đặt 5 vé được xác nhận khi còn 8 ghế. |

