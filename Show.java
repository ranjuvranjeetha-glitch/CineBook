public class Show {
    private final String time;
    private final Seat[] seats;

    public Show(String time, int seatCount) {
        this.time = time;
        this.seats = new Seat[seatCount];

        for (int i = 0; i < seatCount; i++) {
            seats[i] = new Seat(i + 1);
        }
    }

    public String getTime() {
        return time;
    }

    public Seat[] getSeats() {
        return seats;
    }

    public Seat findSeat(int seatNumber) {
        if (seatNumber < 1 || seatNumber > seats.length) {
            return null;
        }

        return seats[seatNumber - 1];
    }
}