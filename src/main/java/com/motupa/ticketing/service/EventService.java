package com.motupa.ticketing.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.motupa.ticketing.entity.BookingStatus;
import com.motupa.ticketing.entity.Event;
import com.motupa.ticketing.exception.CapacityBelowBookedException;
import com.motupa.ticketing.exception.EventHasBookingsException;
import com.motupa.ticketing.exception.EventNotFoundException;
import com.motupa.ticketing.repository.BookingRepository;
import com.motupa.ticketing.repository.EventRepository;
import com.motupa.ticketing.request.EventRequest;
import com.motupa.ticketing.response.EventResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventService {

    private final EventRepository eventRepository;
    
    private final BookingRepository bookingRepository;

    

    public List<EventResponse> findAll() {
        return eventRepository.findAll().stream()
                .map(EventResponse::from)
                .toList();
    }

    public EventResponse findById(Long id) {
        return EventResponse.from(getOrThrow(id));
    }

    @Transactional
    public EventResponse create(EventRequest request) {
        Event event = new Event();
        apply(event, request);
        return EventResponse.from(eventRepository.save(event));
    }

    @Transactional
public EventResponse update(Long id, EventRequest request) {
    Event event = eventRepository.findByIdForUpdate(id)
            .orElseThrow(() -> new EventNotFoundException(id));

    long booked = bookingRepository.sumQuantityByEventAndStatus(id, BookingStatus.CONFIRMED);
    if (request.capacity() < booked) {
        throw new CapacityBelowBookedException(booked, request.capacity());
    }

    apply(event, request);
    return EventResponse.from(event);
}

    @Transactional
    public void delete(Long id) {
        Event event = getOrThrow(id);
        if (bookingRepository.existsById(id)) {
            throw new EventHasBookingsException(id);
        }
        eventRepository.delete(event);
    }

    private Event getOrThrow(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new EventNotFoundException(id));
    }

    private void apply(Event event, EventRequest r) {
        event.setTitle(r.title());
        event.setDescription(r.description());
        event.setVenue(r.venue());
        event.setStartTime(r.startTime());
        event.setCapacity(r.capacity());
        event.setPrice(r.price());
    }
}
