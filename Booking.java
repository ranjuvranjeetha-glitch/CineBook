public class Booking {
    private final String bookingId;
    private final Movie movie;
    private final Show show;
    private final int[] seatNumbers;
    private final int totalAmount;
    private boolean active;

    public Booking(String bookingId, Movie movie, Show show, int[] seatNumbers) {
        this.bookingId = bookingId;
        this.movie = movie;
        this.show = show;
        this.seatNumbers = seatNumbers.clone();
        this.totalAmount = seatNumbers.length * movie.getTicketPrice();
        this.active = true;
    }

    public String getBookingId() {
        return bookingId;
    }

    public Movie getMovie() {
        return movie;
    }

    public Show getShow() {
        return show;
    }

    public int[] getSeatNumbers() {
        return seatNumbers.clone();
    }

    public int getTotalAmount() {
        return totalAmount;
    }

    public boolean isActive() {
        return active;
    }

    public void cancel() {
        if (active) {
            for (int seatNumber : seatNumbers) {
                Seat seat = show.findSeat(seatNumber);

                if (seat != null) {
                    seat.cancel();
                }
            }

            active = false;
        }
    }
}