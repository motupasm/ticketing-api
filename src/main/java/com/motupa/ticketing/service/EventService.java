package com.motupa.ticketing.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.motupa.ticketing.entity.BookingStatus;
import com.motupa.ticketing.entity.Event;
import com.motupa.ticketing.exception.CapacityBelowBookedException;
import com.motupa.ticketing.exception.EventHasBookingsException;
import com.motupa.ticketing.exception.EventNotFoundException;
import com.motupa.ticketing.repository.BookingRepository;
import com.motupa.ticketing.repository.EventBookedCount;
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
        List<Event> events = eventRepository.findAll();
        if (events.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> booked = bookingRepository
                .countConfirmedByEvents(events.stream().map(Event::getId).toList(),
                        BookingStatus.CONFIRMED)
                .stream()
                .collect(Collectors.toMap(EventBookedCount::eventId, EventBookedCount::booked));
        return events.stream()
                .map(e -> EventResponse.from(e, booked.getOrDefault(e.getId(), 0L)))
                .toList();
    }

    public EventResponse findById(Long id) {
        Event event = getOrThrow(id);
        long booked = bookingRepository.sumQuantityByEventAndStatus(id, BookingStatus.CONFIRMED);
        return EventResponse.from(event, booked);
    }

    @Transactional
    public EventResponse create(EventRequest request) {
        Event event = new Event();
        apply(event, request);
        return EventResponse.from(eventRepository.save(event), 0);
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
        return EventResponse.from(event, booked);
    }

    @Transactional
    public void delete(Long id) {
        Event event = getOrThrow(id);
        if (bookingRepository.existsByEventId(id)) {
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