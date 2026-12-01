package vn.rikkei.cinemabox.booking;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.rikkei.cinemabox.common.ResourceNotFoundException;
import vn.rikkei.cinemabox.customer.Customer;
import vn.rikkei.cinemabox.customer.CustomerRepository;
import vn.rikkei.cinemabox.payment.PaymentGateway;
import vn.rikkei.cinemabox.showtime.Showtime;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

@Service
public class BookingService {
    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final ShowtimeRepository showtimeRepository;
    private final PaymentGateway paymentGateway;

    public BookingService(
            BookingRepository bookingRepository,
            CustomerRepository customerRepository,
            ShowtimeRepository showtimeRepository,
            PaymentGateway paymentGateway) {

        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
        this.showtimeRepository = showtimeRepository;
        this.paymentGateway = paymentGateway;
    }

    @Transactional
    public BookingResponse create(BookingRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy khách hàng ID: " + request.getCustomerId()
                ));

        Showtime showtime = showtimeRepository
                .findByIdWithLock(request.getShowtimeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy suất chiếu ID: " + request.getShowtimeId()
                ));

        int quantity = request.getQuantity();

        if (showtime.getAvailableSeats() < quantity) {
            throw new NotEnoughSeatsException("Không đủ ghế. Số ghế còn lại: "
                    + showtime.getAvailableSeats()
            );
        }

        long baseAmount = Math.multiplyExact(showtime.getPrice(), (long) quantity);

        long totalAmount = baseAmount;

        if ("GOLD".equals(customer.getMemberLevel())) {
            totalAmount = Math.multiplyExact(baseAmount, 9L) / 10L;
        }

        String paymentRef = paymentGateway.charge(customer.getId(), totalAmount);

        showtime.setAvailableSeats(showtime.getAvailableSeats() - quantity);

        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setShowtime(showtime);
        booking.setQuantity(quantity);
        booking.setTotalAmount(totalAmount);
        booking.setStatus("CONFIRMED");
        booking.setPaymentRef(paymentRef);

        Booking savedBooking = bookingRepository.save(booking);

        return BookingResponse.from(savedBooking);
    }
}