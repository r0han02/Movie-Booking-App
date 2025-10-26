import java.util.*;

class Movie {
    String name;
    int availableSeats;

    Movie(String name, int seats) {
        this.name = name;
        this.availableSeats = seats;
    }
}

public class MovieBookingSystem {
    static Scanner sc = new Scanner(System.in);
    static List<Movie> movies = new ArrayList<>();

    public static void main(String[] args) {
        movies.add(new Movie("Inception", 10));
        movies.add(new Movie("Avengers: Endgame", 8));
        movies.add(new Movie("Interstellar", 12));
        movies.add(new Movie("The Dark Knight", 15));

        System.out.println("🎬 Welcome to Movie Booking System 🎟️");
        boolean running = true;

        while (running) {
            System.out.println("\n1. View Movies");
            System.out.println("2. Book Tickets");
            System.out.println("3. Exit");
            System.out.print("Enter your choice: ");
            int choice = sc.nextInt();
            sc.nextLine(); // consume newline

            switch (choice) {
                case 1:
                    showMovies();
                    break;
                case 2:
                    bookTicket();
                    break;
                case 3:
                    running = false;
                    System.out.println("Thank you for using Movie Booking System!");
                    break;
                default:
                    System.out.println("Invalid choice. Try again!");
            }
        }
    }

    static void showMovies() {
        System.out.println("\nAvailable Movies:");
        for (int i = 0; i < movies.size(); i++) {
            Movie m = movies.get(i);
            System.out.printf("%d. %s (%d seats left)\n", i + 1, m.name, m.availableSeats);
        }
    }

    static void bookTicket() {
        showMovies();
        System.out.print("Select a movie number: ");
        int movieIndex = sc.nextInt() - 1;

        if (movieIndex < 0 || movieIndex >= movies.size()) {
            System.out.println("Invalid movie selection!");
            return;
        }

        Movie selectedMovie = movies.get(movieIndex);
        System.out.print("Enter number of tickets: ");
        int tickets = sc.nextInt();

        if (tickets <= 0) {
            System.out.println("Invalid ticket count!");
        } else if (tickets > selectedMovie.availableSeats) {
            System.out.println("Not enough seats available!");
        } else {
            selectedMovie.availableSeats -= tickets;
            System.out.printf("✅ Successfully booked %d ticket(s) for '%s'. Enjoy your show! 🍿\n",
                    tickets, selectedMovie.name);
        }
    }
}
