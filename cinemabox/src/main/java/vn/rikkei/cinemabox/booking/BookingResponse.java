package vn.rikkei.cinemabox.booking;

import java.time.LocalDateTime;

public record BookingResponse(
        Long id,
        Long customerId,
        Long showtimeId,
        String movieTitle,
        String roomName,
        LocalDateTime startTime,
        Integer quantity,
        Long totalAmount,
        String status,
        String paymentRef,
        LocalDateTime createdAt
) {

    public static BookingResponse from(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getCustomer().getId(),
                booking.getShowtime().getId(),
                booking.getShowtime().getMovie().getTitle(),
                booking.getShowtime().getRoom().getName(),
                booking.getShowtime().getStartTime(),
                booking.getQuantity(),
                booking.getTotalAmount(),
                booking.getStatus(),
                booking.getPaymentRef(),
                booking.getCreatedAt()
        );
    }
}
