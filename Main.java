import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class Main {

    private static final String[] SHOW_TIMES = {
        "10:00 AM",
        "1:30 PM",
        "6:30 PM"
    };

    private static final Movie[] movies = {
        new Movie(1, "Lakshmiputhra", "Sandalwood • Kannada", 180, SHOW_TIMES),
        new Movie(2, "Brindavihari", "Sandalwood • Kannada", 180, SHOW_TIMES),
        new Movie(3, "Vrushakarma", "Tollywood • Telugu", 200, SHOW_TIMES),
        new Movie(4, "Alias Rukmini", "Tollywood • Telugu", 200, SHOW_TIMES),
        new Movie(5, "Ramayana Part 1", "Pan-India", 250, SHOW_TIMES)
    };

    private static final Booking[] bookings = new Booking[200];

    private static int bookingCount = 0;
    private static int nextBookingNumber = 1001;

    public static void main(String[] args) throws Exception {

        int port = Integer.parseInt(
        System.getenv().getOrDefault("PORT", "8080")
        );

         HttpServer server = HttpServer.create(
      new InetSocketAddress("0.0.0.0", port), 0
        );

        server.createContext("/api/movies", Main::handleMovies);
        server.createContext("/api/seats", Main::handleSeats);
        server.createContext("/api/book", Main::handleBook);
        server.createContext("/api/cancel", Main::handleCancel);
        server.createContext("/", Main::handleFiles);

        server.setExecutor(null);
        server.start();

        System.out.println("Movie Ticket Booking System started!");
        System.out.println("Open http://localhost:8080");
        System.out.println("Keep this terminal open while using the website.");
    }

    private static void handleMovies(HttpExchange exchange) throws IOException {

        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
            sendJson(exchange, 405,
                "{\"success\":false,\"message\":\"Method not allowed.\"}");
            return;
        }

        StringBuilder json = new StringBuilder(
            "{\"success\":true,\"movies\":["
        );

        for (int i = 0; i < movies.length; i++) {

            Movie movie = movies[i];

            if (i > 0) {
                json.append(",");
            }

            json.append("{")
                .append("\"id\":").append(movie.getId()).append(",")
                .append("\"name\":\"").append(escape(movie.getName())).append("\",")
                .append("\"category\":\"").append(escape(movie.getCategory())).append("\",")
                .append("\"price\":").append(movie.getTicketPrice()).append(",")
                .append("\"shows\":[");

            Show[] shows = movie.getShows();

            for (int j = 0; j < shows.length; j++) {
                if (j > 0) {
                    json.append(",");
                }

                json.append("\"")
                    .append(escape(shows[j].getTime()))
                    .append("\"");
            }

            json.append("]}");
        }

        json.append("]}");

        sendJson(exchange, 200, json.toString());
    }

    private static void handleSeats(HttpExchange exchange) throws IOException {

        Map<String, String> params = getParams(exchange);

        int movieId = parseInt(params.get("movieId"), -1);
        int showIndex = parseInt(params.get("showIndex"), -1);

        Movie movie = findMovie(movieId);

        if (movie == null ||
            showIndex < 0 ||
            showIndex >= movie.getShows().length) {

            sendJson(exchange, 400,
                "{\"success\":false,\"message\":\"Please select a valid movie and show.\"}");

            return;
        }

        Seat[] seats = movie.getShows()[showIndex].getSeats();

        StringBuilder json = new StringBuilder(
            "{\"success\":true,\"seats\":["
        );

        for (int i = 0; i < seats.length; i++) {

            if (i > 0) {
                json.append(",");
            }

            json.append("{\"number\":")
                .append(seats[i].getNumber())
                .append(",\"booked\":")
                .append(seats[i].isBooked())
                .append("}");
        }

        json.append("]}");

        sendJson(exchange, 200, json.toString());
    }

    private static void handleBook(HttpExchange exchange) throws IOException {

        if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
            sendJson(exchange, 405,
                "{\"success\":false,\"message\":\"Method not allowed.\"}");
            return;
        }

        Map<String, String> params = getParams(exchange);

        int movieId = parseInt(params.get("movieId"), -1);
        int showIndex = parseInt(params.get("showIndex"), -1);

        String seatsText = params.getOrDefault("seats", "");

        Movie movie = findMovie(movieId);

        if (movie == null ||
            showIndex < 0 ||
            showIndex >= movie.getShows().length) {

            sendJson(exchange, 400,
                "{\"success\":false,\"message\":\"Invalid movie or show selection.\"}");

            return;
        }

        if (bookingCount >= bookings.length) {
            sendJson(exchange, 400,
                "{\"success\":false,\"message\":\"Booking limit reached for this demo.\"}");
            return;
        }

        String[] parts = seatsText.split(",");

        if (seatsText.isBlank() || parts.length == 0) {
            sendJson(exchange, 400,
                "{\"success\":false,\"message\":\"Please select at least one seat.\"}");
            return;
        }

        int[] seatNumbers = new int[parts.length];
        Set<Integer> uniqueSeats = new HashSet<>();

        Show show = movie.getShows()[showIndex];

        try {
            for (int i = 0; i < parts.length; i++) {

                int number = Integer.parseInt(parts[i].trim());

                if (!uniqueSeats.add(number)) {
                    sendJson(exchange, 400,
                        "{\"success\":false,\"message\":\"A seat was selected more than once.\"}");
                    return;
                }

                Seat seat = show.findSeat(number);

                if (seat == null) {
                    sendJson(exchange, 400,
                        "{\"success\":false,\"message\":\"Invalid seat number.\"}");
                    return;
                }

                if (seat.isBooked()) {
                    sendJson(exchange, 409,
                        "{\"success\":false,\"message\":\"Seat " + number +
                        " is already booked. Please choose another seat.\"}");
                    return;
                }

                seatNumbers[i] = number;
            }

        } catch (NumberFormatException ex) {
            sendJson(exchange, 400,
                "{\"success\":false,\"message\":\"Invalid seat selection.\"}");
            return;
        }

        for (int seatNumber : seatNumbers) {
            show.findSeat(seatNumber).book();
        }

        String bookingId = "MTB" + nextBookingNumber++;

        Booking booking = new Booking(
            bookingId, movie, show, seatNumbers
        );

        bookings[bookingCount++] = booking;

        String json = "{\"success\":true,"
            + "\"bookingId\":\"" + bookingId + "\","
            + "\"movie\":\"" + escape(movie.getName()) + "\","
            + "\"show\":\"" + escape(show.getTime()) + "\","
            + "\"seats\":\"" + joinSeats(seatNumbers) + "\","
            + "\"total\":" + booking.getTotalAmount()
            + "}";

        sendJson(exchange, 200, json);
    }

    private static void handleCancel(HttpExchange exchange) throws IOException {

        if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
            sendJson(exchange, 405,
                "{\"success\":false,\"message\":\"Method not allowed.\"}");
            return;
        }

        Map<String, String> params = getParams(exchange);

        String bookingId = params.getOrDefault(
            "bookingId", ""
        ).trim();

        if (bookingId.isEmpty()) {
            sendJson(exchange, 400,
                "{\"success\":false,\"message\":\"Enter your booking ID.\"}");
            return;
        }

        for (Booking booking : bookings) {

            if (booking != null &&
                booking.getBookingId().equalsIgnoreCase(bookingId)) {

                if (!booking.isActive()) {
                    sendJson(exchange, 400,
                        "{\"success\":false,\"message\":\"This booking has already been cancelled.\"}");
                    return;
                }

                booking.cancel();

                sendJson(exchange, 200,
                    "{\"success\":true,\"message\":\"Booking cancelled. Your seats are now available again.\"}");

                return;
            }
        }

        sendJson(exchange, 404,
            "{\"success\":false,\"message\":\"Booking ID not found. Please check and try again.\"}");
    }

    private static void handleFiles(HttpExchange exchange) throws IOException {

        String requestPath = exchange.getRequestURI().getPath();

        if (requestPath.equals("/")) {
            requestPath = "/index.html";
        }

        Path base = Paths.get(".").toAbsolutePath().normalize();

        Path file = base.resolve(
            requestPath.substring(1)
        ).normalize();

        if (!file.startsWith(base) ||
            !Files.exists(file) ||
            Files.isDirectory(file)) {

            sendText(exchange, 404, "File not found.");
            return;
        }

        String contentType = "application/octet-stream";

        String name = file.getFileName().toString().toLowerCase();

        if (name.endsWith(".html")) {
            contentType = "text/html; charset=UTF-8";
        } else if (name.endsWith(".css")) {
            contentType = "text/css; charset=UTF-8";
        } else if (name.endsWith(".js")) {
            contentType = "application/javascript; charset=UTF-8";
        } else if (name.endsWith(".svg")) {
            contentType = "image/svg+xml";
        }

        byte[] data = Files.readAllBytes(file);

        exchange.getResponseHeaders().set(
            "Content-Type", contentType
        );

        exchange.sendResponseHeaders(200, data.length);

        try (OutputStream out = exchange.getResponseBody()) {
            out.write(data);
        }
    }

    private static Map<String, String> getParams(
        HttpExchange exchange
    ) throws IOException {

        String raw;

        if (exchange.getRequestMethod().equalsIgnoreCase("GET")) {
            raw = exchange.getRequestURI().getRawQuery();
        } else {
            raw = new String(
                exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8
            );
        }

        Map<String, String> params = new HashMap<>();

        if (raw == null || raw.isBlank()) {
            return params;
        }

        for (String pair : raw.split("&")) {

            String[] parts = pair.split("=", 2);

            String key = URLDecoder.decode(
                parts[0], StandardCharsets.UTF_8
            );

            String value = parts.length > 1
                ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
                : "";

            params.put(key, value);
        }

        return params;
    }

    private static Movie findMovie(int id) {

        for (Movie movie : movies) {
            if (movie.getId() == id) {
                return movie;
            }
        }

        return null;
    }

    private static int parseInt(String value, int fallback) {

        try {
            return Integer.parseInt(value);
        } catch (Exception ex) {
            return fallback;
        }
    }

    private static String joinSeats(int[] seats) {

        StringJoiner joiner = new StringJoiner(", ");

        for (int seat : seats) {
            joiner.add(String.valueOf(seat));
        }

        return joiner.toString();
    }

    private static String escape(String value) {

        return value.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "");
    }

    private static void sendJson(
        HttpExchange exchange,
        int status,
        String body
    ) throws IOException {

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8"
        );

        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static void sendText(
        HttpExchange exchange,
        int status,
        String body
    ) throws IOException {

        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", "text/plain; charset=UTF-8"
        );

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}