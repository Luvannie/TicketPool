package dev.ticketpool.catalog.app;

import java.util.List;

public record SectionLayout(String code, String name, List<RowLayout> rows) {}
