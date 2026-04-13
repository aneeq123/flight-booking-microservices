package com.tus.bookingservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.tus.bookingservice.entity.Booking;

public interface BookingRepository extends JpaRepository<Booking, Long> {

}