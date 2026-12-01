package vn.rikkei.cinemabox.showtime;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ShowtimeResponse {
    private Long id;
    private String movieTitle;
    private String roomName;
    private String startTime;
    private Long price;
    private Integer availableSeats;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    public ShowtimeResponse(Showtime showtime) {
        this.id = showtime.getId();
        this.movieTitle = showtime.getMovie().getTitle();
        this.roomName = showtime.getRoom().getName();
        this.startTime = showtime.getStartTime().format(FORMATTER);
        this.price = showtime.getPrice();
        this.availableSeats = showtime.getAvailableSeats();
    }

    public Long getId() {
        return id;
    }

    public String getMovieTitle() {
        return movieTitle;
    }

    public String getRoomName() {
        return roomName;
    }

    public String getStartTime() {
        return startTime;
    }

    public Long getPrice() {
        return price;
    }

    public Integer getAvailableSeats() {
        return availableSeats;
    }
}
