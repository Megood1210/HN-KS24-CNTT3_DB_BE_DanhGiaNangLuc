package vn.rikkei.cinemabox.booking;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class BookingConcurrencyTest {
    @Autowired
    private BookingService bookingService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final Long showtimeId = 7L;
    private Integer originalSeats;
    private Long lastBookingId;

    @BeforeEach
    void setUp() {
        originalSeats = jdbcTemplate.queryForObject(
                "SELECT available_seats FROM showtimes WHERE id = ?",
                Integer.class,
                showtimeId
        );

        lastBookingId = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(id), 0) FROM bookings",
                Long.class
        );

        assertNotNull(originalSeats);
        assertEquals(8, originalSeats,
                "Suất chiếu ID 7 phải có 8 ghế trước khi kiểm thử");
    }

    @AfterEach
    void cleanUp() {
        if (lastBookingId != null && originalSeats != null) {
            jdbcTemplate.update(
                    "DELETE FROM bookings WHERE showtime_id = ? AND id > ?",
                    showtimeId,
                    lastBookingId
            );

            jdbcTemplate.update(
                    "UPDATE showtimes SET available_seats = ? WHERE id = ?",
                    originalSeats,
                    showtimeId
            );
        }
    }

    @Test
    void shouldNotOversellWhenTwoRequestsArriveAtSameTime() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            var task = (java.util.concurrent.Callable<String>) () -> {
                ready.countDown();

                if (!start.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Không nhận được tín hiệu bắt đầu kiểm thử"
                    );
                }

                BookingRequest request = new BookingRequest();
                request.setCustomerId(2L);
                request.setShowtimeId(showtimeId);
                request.setQuantity(5);

                try {
                    bookingService.create(request);
                    return "SUCCESS";
                } catch (NotEnoughSeatsException exception) {
                    return "NOT_ENOUGH_SEATS";
                }
            };

            Future<String> first = executor.submit(task);
            Future<String> second = executor.submit(task);

            assertTrue(
                    ready.await(5, TimeUnit.SECONDS),
                    "Hai luồng chưa sẵn sàng"
            );

            start.countDown();

            List<String> results = List.of(first.get(15, TimeUnit.SECONDS),
                    second.get(15, TimeUnit.SECONDS)
            );

            assertEquals(
                    1,
                    results.stream().filter("SUCCESS"::equals).count(),
                    "Phải có đúng một yêu cầu thành công"
            );

            assertEquals(
                    1,
                    results.stream().filter("NOT_ENOUGH_SEATS"::equals).count(),
                    "Phải có đúng một yêu cầu bị từ chối"
            );

            Integer remainingSeats = jdbcTemplate.queryForObject(
                    "SELECT available_seats FROM showtimes WHERE id = ?",
                    Integer.class,
                    showtimeId
            );

            assertEquals(3, remainingSeats,
                    "Sau khi đặt 5 vé, phải còn 3 ghế");

            Integer confirmedQuantity = jdbcTemplate.queryForObject(
                    """
                    SELECT COALESCE(SUM(quantity), 0)
                    FROM bookings
                    WHERE showtime_id = ?
                      AND id > ?
                      AND status = 'CONFIRMED'
                    """,
                    Integer.class,
                    showtimeId,
                    lastBookingId
            );

            assertEquals(5, confirmedQuantity, "Chỉ được xác nhận tổng cộng 5 vé");
            assertTrue(remainingSeats >= 0, "Số ghế còn lại không được âm");

        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }
}
