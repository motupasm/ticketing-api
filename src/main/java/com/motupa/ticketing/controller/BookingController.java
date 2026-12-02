package com.motupa.ticketing.controller;

import java.util.List;


import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.motupa.ticketing.request.BookingRequest;
import com.motupa.ticketing.response.BookingResponse;
import com.motupa.ticketing.service.BookingService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService bookingService;

    @PostMapping
    @ResponseStatus (HttpStatus.CREATED)
    public BookingResponse create(@AuthenticationPrincipal Jwt jwt , @Valid @RequestBody BookingRequest request){
        return bookingService.create(userId(jwt), request);
    }

    @GetMapping
    public List<BookingResponse> mine(@AuthenticationPrincipal Jwt jwt){
        return bookingService.findMine(userId(jwt));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@AuthenticationPrincipal Jwt jwt , @PathVariable Long id){
        bookingService.cancel(userId(jwt), id);
    }

    private Long userId(Jwt jwt){
        return Long.valueOf(jwt.getSubject());
    }
}
