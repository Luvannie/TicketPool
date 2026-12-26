package dev.ticketpool.booking.app;

public sealed interface BookingEvent {

  record Confirmed() implements BookingEvent {}

  record Failed(String code) implements BookingEvent {}

  record Expired() implements BookingEvent {}

  record Cancelled() implements BookingEvent {}
}
