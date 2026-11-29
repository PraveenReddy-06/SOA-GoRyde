package com.goryde.ride;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.goryde.ride.integration.driver.DriverMatchResponse;
import com.goryde.ride.integration.driver.DriverServiceClient;
import com.goryde.ride.model.Ride;
import com.goryde.ride.model.RideStatus;
import com.goryde.ride.repository.RideRepository;
import com.goryde.ride.service.ScheduledRideDispatcher;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:prebooking;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop", "eureka.client.enabled=false",
        "ride.dispatch-interval-ms=3600000"
})
@AutoConfigureMockMvc
class ScheduledRideIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired RideRepository rides;
    @Autowired ScheduledRideDispatcher dispatcher;
    @MockitoBean DriverServiceClient drivers;

    private String booking(Instant pickup) {
        return """
                {"pickupLocation":"Campus","dropLocation":"Station","pickupLatitude":16.4,
                 "pickupLongitude":80.6,"dropLatitude":16.5,"dropLongitude":80.7,
                 "scheduledPickupAt":"%s"}
                """.formatted(pickup);
    }

    private long reserve() throws Exception {
        String response = mvc.perform(post("/api/rides").header("X-Authenticated-User-Id", "42")
                .contentType("application/json").content(booking(Instant.now().plusSeconds(3600))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.scheduledPickupAt").exists())
                .andExpect(jsonPath("$.status").value("REQUESTED")).andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("id").asLong();
    }

    private void makeDue(long id) {
        Ride ride = rides.findById(id).orElseThrow();
        ride.setScheduledPickupAt(Instant.now().minusSeconds(10));
        rides.save(ride);
    }

    @Test
    void waitsUntilDueThenRetriesUntilAssignedOnce() throws Exception {
        long id = reserve();
        dispatcher.dispatchDueRides();
        verifyNoInteractions(drivers);
        makeDue(id);
        when(drivers.findNearestDriver(anyString(), anyString()))
                .thenReturn(null, new DriverMatchResponse(7L, "AVAILABLE"));
        dispatcher.dispatchDueRides();
        assertThat(rides.findById(id).orElseThrow().getStatus()).isEqualTo(RideStatus.REQUESTED);
        dispatcher.dispatchDueRides();
        dispatcher.dispatchDueRides();
        assertThat(rides.findById(id).orElseThrow().getDriverId()).isEqualTo(7L);
        verify(drivers, times(2)).findNearestDriver(anyString(), anyString());
    }

    @Test
    void ownerCanCancelAndCancelledBookingsAreSkipped() throws Exception {
        long id = reserve();
        mvc.perform(post("/api/rides/{id}/cancel", id).header("X-Authenticated-User-Id", "11"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/rides/{id}/cancel", id).header("X-Authenticated-User-Id", "42"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        makeDue(id);
        dispatcher.dispatchDueRides();
        verifyNoInteractions(drivers);
    }

    @Test
    void rejectsPastPickup() throws Exception {
        mvc.perform(post("/api/rides").header("X-Authenticated-User-Id", "42")
                .contentType("application/json").content(booking(Instant.EPOCH)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.details.scheduledPickupAt").exists());
    }
}
