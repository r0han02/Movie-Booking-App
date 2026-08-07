package com.moviebookerz.web;

import com.moviebookerz.model.Movie;
import com.moviebookerz.model.Showtime;
import com.moviebookerz.service.MovieStore;
import com.moviebookerz.web.dto.Views;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class MovieController {

    private final MovieStore store;
    private final ViewMapper mapper;

    public MovieController(MovieStore store, ViewMapper mapper) {
        this.store = store;
        this.mapper = mapper;
    }

    @GetMapping("/movies")
    public List<Views.MovieSummary> movies(
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "genre", required = false) String genre) {
        return store.findMovies(query, genre).stream().map(mapper::movieSummary).toList();
    }

    @GetMapping("/genres")
    public List<String> genres() {
        return store.genres();
    }

    @GetMapping("/movies/{id}")
    public Views.MovieDetail movie(@PathVariable("id") int id) {
        Movie movie = store.requireMovie(id);
        List<Views.ShowtimeSummary> showtimes = store.showtimesFor(id).stream()
                .map(s -> mapper.showtimeSummary(movie, s))
                .toList();
        return new Views.MovieDetail(mapper.movieSummary(movie), showtimes);
    }

    @GetMapping("/showtimes/{id}/seats")
    public Views.SeatMap seats(@PathVariable("id") int id) {
        Showtime showtime = store.requireShowtime(id);
        Movie movie = store.requireMovie(showtime.getMovieId());
        return mapper.seatMap(movie, showtime);
    }
}
