package dev.ticketpool.catalog.web;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

record CreateEventRequest(
    @NotBlank @Size(max = 200) String title,
    @NotNull @Future Instant startsAt,
    @NotNull UUID venueId) {}
