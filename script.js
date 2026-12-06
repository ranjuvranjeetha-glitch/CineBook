const movieList = document.getElementById("movie-list");
const movieSelect = document.getElementById("movie-select");
const showSelect = document.getElementById("show-select");
const seatGrid = document.getElementById("seat-grid");

const ticketPrice = document.getElementById("ticket-price");
const selectedCount = document.getElementById("selected-count");
const totalAmount = document.getElementById("total-amount");

const confirmButton = document.getElementById("confirm-button");
const bookingMessage = document.getElementById("booking-message");

const cancelButton = document.getElementById("cancel-button");
const cancelId = document.getElementById("cancel-id");
const cancelMessage = document.getElementById("cancel-message");

let movies = [];
let selectedMovie = null;
let selectedSeats = [];

async function loadMovies() {
    try {
        const response = await fetch("/api/movies");
        const data = await response.json();

        if (!data.success) {
            throw new Error("Could not load movies.");
        }

        movies = data.movies;

        movieList.innerHTML = "";
        movieSelect.innerHTML =
            '<option value="">Choose a movie</option>';

        movies.forEach(movie => {

            const option = document.createElement("option");
            option.value = movie.id;
            option.textContent = movie.name;
            movieSelect.appendChild(option);

            const card = document.createElement("article");
            card.className = "movie-card";

            const poster = document.createElement("div");
            poster.className = "poster";

            const posterImage = document.createElement("img");
           const posterFiles = {
              1: "images/lakshmiputhra.jpeg",
              2: "images/brundavihari.jpeg",
              3: "images/vrushakarma.jpeg",
              4: "images/alias rukmini.jpeg",
              5: "images/ramayana.jpeg"
              };

            posterImage.src = posterFiles[movie.id];
            posterImage.alt = `${movie.name} movie poster`;
            posterImage.className = "poster-image";

            poster.appendChild(posterImage);

            const info = document.createElement("div");
            info.className = "movie-info";

            const title = document.createElement("h3");
            title.textContent = movie.name;

            const category = document.createElement("p");
            category.textContent = movie.category;

            const bottom = document.createElement("div");
            bottom.className = "movie-bottom";

            const price = document.createElement("span");
            price.className = "price";
            price.textContent = `₹${movie.price} / seat`;

            const book = document.createElement("button");
            book.className = "small-book";
            book.textContent = "Book now";

            book.addEventListener("click", () => {
                movieSelect.value = String(movie.id);

                movieSelect.dispatchEvent(
                    new Event("change")
                );

                document.getElementById("booking")
                    .scrollIntoView({ behavior: "smooth" });
            });

            bottom.append(price, book);
            info.append(title, category, bottom);
            card.append(poster, info);

            movieList.appendChild(card);
        });

    } catch (error) {
        movieList.textContent =
            "Unable to load movies. Make sure the Java server is running.";
    }
}

function updateSummary() {
    const count = selectedSeats.length;

    const total = selectedMovie
        ? count * selectedMovie.price
        : 0;

    selectedCount.textContent = String(count);
    totalAmount.textContent = `₹${total}`;

    confirmButton.disabled = count === 0;
}

function showMessage(element, message, isError = false) {
    element.textContent = message;
    element.classList.toggle("error", isError);
}

async function loadSeats() {
    selectedSeats = [];
    seatGrid.innerHTML = "";

    updateSummary();
    bookingMessage.textContent = "";

    if (!selectedMovie || showSelect.value === "") {
        seatGrid.textContent =
            "Choose a movie and show time to view seats.";
        return;
    }

    try {
        const url =
            `/api/seats?movieId=${selectedMovie.id}&showIndex=${showSelect.value}`;

        const response = await fetch(url);
        const data = await response.json();

        if (!data.success) {
            throw new Error(data.message || "Unable to load seats.");
        }

        data.seats.forEach(seatData => {
            const button = document.createElement("button");

            button.className = "seat";
            button.textContent = seatData.number;
            button.type = "button";

            button.disabled = seatData.booked;

            button.title = seatData.booked
                ? "Already booked"
                : `Seat ${seatData.number}`;

            if (!seatData.booked) {
                button.addEventListener("click", () => {

                    if (selectedSeats.includes(seatData.number)) {
                        selectedSeats = selectedSeats.filter(
                            number => number !== seatData.number
                        );

                        button.classList.remove("is-selected");

                    } else {
                        selectedSeats.push(seatData.number);
                        button.classList.add("is-selected");
                    }

                    selectedSeats.sort((a, b) => a - b);

                    updateSummary();
                });
            }

            seatGrid.appendChild(button);
        });

    } catch (error) {
        seatGrid.textContent = error.message;
    }
}

movieSelect.addEventListener("change", () => {
    selectedMovie = movies.find(
        movie => movie.id === Number(movieSelect.value)
    ) || null;

    showSelect.innerHTML =
        '<option value="">Choose a show time</option>';

    showSelect.disabled = !selectedMovie;

    ticketPrice.innerHTML = selectedMovie
        ? `₹${selectedMovie.price} <small>/ seat</small>`
        : '₹0 <small>/ seat</small>';

    if (selectedMovie) {
        selectedMovie.shows.forEach((time, index) => {
            const option = document.createElement("option");

            option.value = index;
            option.textContent = time;

            showSelect.appendChild(option);
        });
    }

    loadSeats();
});

showSelect.addEventListener("change", loadSeats);

confirmButton.addEventListener("click", async () => {

    if (
        !selectedMovie ||
        showSelect.value === "" ||
        selectedSeats.length === 0
    ) {
        showMessage(
            bookingMessage,
            "Choose a movie, show time and at least one seat.",
            true
        );
        return;
    }

    confirmButton.disabled = true;

    showMessage(
        bookingMessage,
        "Processing your booking..."
    );

    const body = new URLSearchParams({
        movieId: String(selectedMovie.id),
        showIndex: showSelect.value,
        seats: selectedSeats.join(",")
    });

    try {
        const response = await fetch("/api/book", {
            method: "POST",
            body: body
        });

        const data = await response.json();

        if (!response.ok || !data.success) {
            throw new Error(
                data.message || "Booking could not be completed."
            );
        }

        document.getElementById("receipt-movie").textContent =
            data.movie;

        document.getElementById("receipt-id").textContent =
            data.bookingId;

        document.getElementById("receipt-show").textContent =
            data.show;

        document.getElementById("receipt-seats").textContent =
            data.seats;

        document.getElementById("receipt-total").textContent =
            `₹${data.total}`;

        document.getElementById("receipt-section").hidden = false;

        showMessage(
            bookingMessage,
            `Booking successful! Your booking ID is ${data.bookingId}.`
        );

        selectedSeats = [];

        updateSummary();

        await loadSeats();

        document.getElementById("receipt-section")
            .scrollIntoView({ behavior: "smooth" });

    } catch (error) {
        showMessage(
            bookingMessage,
            error.message,
            true
        );

        confirmButton.disabled = selectedSeats.length === 0;

        await loadSeats();
    }
});

document.getElementById("print-button")
    .addEventListener("click", () => {
        window.print();
    });

cancelButton.addEventListener("click", async () => {

    const bookingId = cancelId.value.trim();

    if (!bookingId) {
        showMessage(
            cancelMessage,
            "Please enter your booking ID.",
            true
        );
        return;
    }

    cancelButton.disabled = true;

    const body = new URLSearchParams({
        bookingId: bookingId
    });

    try {
        const response = await fetch("/api/cancel", {
            method: "POST",
            body: body
        });

        const data = await response.json();

        if (!response.ok || !data.success) {
            throw new Error(
                data.message || "Cancellation failed."
            );
        }

        showMessage(cancelMessage, data.message);

        cancelId.value = "";

        if (selectedMovie && showSelect.value !== "") {
            await loadSeats();
        }

    } catch (error) {
        showMessage(
            cancelMessage,
            error.message,
            true
        );

    } finally {
        cancelButton.disabled = false;
    }
});

loadMovies();