package dev.ticketpool.catalog;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.ticketpool.catalog.domain.EventStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@AutoConfigureMockMvc
class EventApiTest extends IntegrationTest {

  @Autowired MockMvc mvc;

  private static RequestPostProcessor customer() {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_customer"));
  }

  private static RequestPostProcessor organizer() {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_organizer"));
  }

  @Test
  void anonymousRequestIsUnauthorized() throws Exception {
    mvc.perform(get("/api/events")).andExpect(status().isUnauthorized());
  }

  @Test
  void healthIsPublic() throws Exception {
    mvc.perform(get("/actuator/health")).andExpect(status().isOk());
  }

  @Test
  void customerListsPublishedEvents() throws Exception {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    saveEvent(venue, "Hòa nhạc", Instant.parse("2027-03-01T19:00:00Z"), EventStatus.PUBLISHED);

    mvc.perform(get("/api/events").with(customer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[0].title").value("Hòa nhạc"))
        .andExpect(jsonPath("$.items[0].venueName").value("Nhà hát Lớn"))
        .andExpect(jsonPath("$.total").value(1));
  }

  @Test
  void oversizedPageIsRejected() throws Exception {
    mvc.perform(get("/api/events").param("size", "1000").with(customer()))
        .andExpect(status().isBadRequest());
  }

  @Test
  void hugePageNumberIsRejectedNotServerError() throws Exception {
    for (String page : new String[] {"999999999", "2147483647"}) {
      mvc.perform(get("/api/events").param("page", page).with(customer()))
          .andExpect(status().isBadRequest());
    }
  }

  @Test
  void draftEventLayoutIsNotFound() throws Exception {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    var draft = saveEvent(venue, "Nháp", Instant.parse("2027-04-01T19:00:00Z"), EventStatus.DRAFT);

    mvc.perform(get("/api/events/" + draft.getId() + "/layout").with(customer()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"));
  }

  @Test
  void unknownEventReturnsProblemDetailWithBusinessCode() throws Exception {
    mvc.perform(get("/api/events/" + UUID.randomUUID()).with(customer()))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"));
  }

  @Test
  void layoutReturnsSectionsAndRows() throws Exception {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    var event = saveEvent(venue, "Hòa nhạc", Instant.parse("2027-03-01T19:00:00Z"), EventStatus.PUBLISHED);

    mvc.perform(get("/api/events/" + event.getId() + "/layout").with(customer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.sections[0].code").value("A"))
        .andExpect(jsonPath("$.sections[0].rows[0].seatCount").value(10))
        .andExpect(jsonPath("$.sections[1].rows[0].seatCount").value(8));
  }

  @Test
  void customerCannotCreateEvents() throws Exception {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    mvc.perform(post("/api/events").with(customer()).contentType(MediaType.APPLICATION_JSON)
            .content(body("Kịch", "2027-06-01T19:00:00Z", venue.getId())))
        .andExpect(status().isForbidden());
  }

  @Test
  void organizerCreatesEvent() throws Exception {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    mvc.perform(post("/api/events").with(organizer()).contentType(MediaType.APPLICATION_JSON)
            .content(body("Kịch", "2027-06-01T19:00:00Z", venue.getId())))
        .andExpect(status().isCreated())
        .andExpect(header().exists("Location"))
        .andExpect(jsonPath("$.title").value("Kịch"));
  }

  @Test
  void blankTitleIsRejected() throws Exception {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    mvc.perform(post("/api/events").with(organizer()).contentType(MediaType.APPLICATION_JSON)
            .content(body("", "2027-06-01T19:00:00Z", venue.getId())))
        .andExpect(status().isBadRequest());
  }

  @Test
  void unknownVenueIsRejectedWithBusinessCode() throws Exception {
    mvc.perform(post("/api/events").with(organizer()).contentType(MediaType.APPLICATION_JSON)
            .content(body("Kịch", "2027-06-01T19:00:00Z", UUID.randomUUID())))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VENUE_NOT_FOUND"));
  }

  private static String body(String title, String startsAt, UUID venueId) {
    return "{\"title\":\"" + title + "\",\"startsAt\":\"" + startsAt + "\",\"venueId\":\"" + venueId + "\"}";
  }
}
