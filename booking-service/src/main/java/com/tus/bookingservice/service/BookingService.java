package com.tus.bookingservice.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.tus.bookingservice.client.FlightClient;
import com.tus.bookingservice.entity.Booking;
import com.tus.bookingservice.repository.BookingRepository;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final FlightClient flightClient;

    public BookingService(BookingRepository bookingRepository, FlightClient flightClient) {
        this.bookingRepository = bookingRepository;
        this.flightClient = flightClient;
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    public Optional<Booking> getBookingById(Long id) {
        return bookingRepository.findById(id);
    }

    public Booking saveBooking(Booking booking) {
        flightClient.getFlightById(booking.getFlightId());
        return bookingRepository.save(booking);
    }
}