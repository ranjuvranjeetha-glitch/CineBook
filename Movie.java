public class Movie {
    private final int id;
    private final String name;
    private final String category;
    private final int ticketPrice;
    private final Show[] shows;

    public Movie(int id, String name, String category, int ticketPrice, String[] showTimes) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.ticketPrice = ticketPrice;
        this.shows = new Show[showTimes.length];

        for (int i = 0; i < showTimes.length; i++) {
            this.shows[i] = new Show(showTimes[i], 20);
        }
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public int getTicketPrice() { return ticketPrice; }
    public Show[] getShows() { return shows; }
}