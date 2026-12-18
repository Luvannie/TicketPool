package dev.ticketpool.catalog.app;

import java.util.List;
import java.util.UUID;

public record EventLayout(UUID eventId, List<SectionLayout> sections) {}
