package za.co.benedict.acidfin.mockproject.controllers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import za.co.benedict.acidfin.mockproject.user.Role;
import za.co.benedict.acidfin.mockproject.user.User;
import za.co.benedict.acidfin.mockproject.user.UserRepository;
import za.co.benedict.acidfin.mockproject.vehicle.Vehicle;
import za.co.benedict.acidfin.mockproject.vehicle.VehicleRepository;
import za.co.benedict.acidfin.mockproject.vehicle.VehicleRequest;
import za.co.benedict.acidfin.mockproject.vehicle.VehicleResponse;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

class VehicleApiControllerTest {

    private final VehicleRepository vehicleRepository = Mockito.mock(VehicleRepository.class);
    private final UserRepository userRepository = Mockito.mock(UserRepository.class);
    private final VehicleApiController controller = new VehicleApiController(vehicleRepository, userRepository);

    @Test
    @DisplayName("GET /api/vehicles/all returns 401 when unauthenticated")
    void list_unauthenticated_returns401() {
        ResponseEntity<List<VehicleResponse>> response = controller.list(null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("GET /api/vehicles/all returns only current user's vehicles for ROLE_USER")
    void list_user_seesOwnVehicles() {
        User data = user(1L, "data", Role.user);
        given(userRepository.findByUsername("data")).willReturn(Optional.of(data));

        Vehicle v1 = vehicle(10L, "Suzuki", "Swift", 2021, data);
        given(vehicleRepository.findBySubmitter_Id(1L)).willReturn(List.of(v1));

        var auth = new UsernamePasswordAuthenticationToken("data", "N/A",
                List.of(new SimpleGrantedAuthority("ROLE_USER")));

        ResponseEntity<List<VehicleResponse>> response = controller.list(auth);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0).getMake()).isEqualTo("Suzuki");
        assertThat(response.getBody().get(0).getSubmitterUsername()).isEqualTo("data");
    }

    @Test
    @DisplayName("GET /api/vehicles/all returns all vehicles for ROLE_ADMIN")
    void list_admin_seesAllVehicles() {
        User admin = user(2L, "admin", Role.admin);

        Vehicle v1 = vehicle(10L, "Suzuki", "Swift", 2021, user(1L, "data", Role.user));
        Vehicle v2 = vehicle(11L, "Hyundai", "i30N", 2022, admin);
        given(vehicleRepository.findAll()).willReturn(List.of(v1, v2));

        var auth = new UsernamePasswordAuthenticationToken("admin", "N/A",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        ResponseEntity<List<VehicleResponse>> response = controller.list(auth);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(2);
    }

    @Test
    @DisplayName("POST /api/vehicles requires authentication")
    void create_requiresAuth() {
        VehicleRequest req = new VehicleRequest();
        req.setMake("Ford");
        req.setModel("Fiesta");
        req.setYear(2020);

        ResponseEntity<?> response = controller.create(req, null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("POST /api/vehicles rejects invalid year with 400")
    void create_invalidYear_400() {
        VehicleRequest req = new VehicleRequest();
        req.setMake("Ford");
        req.setModel("Fiesta");
        req.setYear(5000);

        UserDetails principal = org.springframework.security.core.userdetails.User
                .withUsername("data").password("x").roles("USER").build();

        ResponseEntity<?> response = controller.create(req, principal);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().toString()).contains("Year must be between");
    }

    @Test
    @DisplayName("POST /api/vehicles returns 409 on duplicate for same user")
    void create_duplicate_409() {
        User data = user(1L, "data", Role.user);
        given(userRepository.findByUsername("data")).willReturn(Optional.of(data));

        VehicleRequest req = new VehicleRequest();
        req.setMake("Ford");
        req.setModel("Fiesta");
        req.setYear(2020);

        given(vehicleRepository.existsByMakeAndModelAndYearAndSubmitter_Id("Ford", "Fiesta", 2020, 1L))
                .willReturn(true);

        // specify whole class name because this coincides with our User entity
        UserDetails principal = org.springframework.security.core.userdetails.User
                .withUsername("data").password("x").roles("USER").build();

        ResponseEntity<?> response = controller.create(req, principal);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("POST /api/vehicles creates vehicle and returns 201 with payload")
    void create_success_201() {
        User data = user(1L, "data", Role.user);
        given(userRepository.findByUsername("data")).willReturn(Optional.of(data));

        VehicleRequest req = new VehicleRequest();
        req.setMake("Ford");
        req.setModel("Fiesta");
        req.setYear(2020);

        given(vehicleRepository.existsByMakeAndModelAndYearAndSubmitter_Id("Ford", "Fiesta", 2020, 1L))
                .willReturn(false);

        given(vehicleRepository.save(ArgumentMatchers.any(Vehicle.class)))
                .willAnswer(inv -> {
                    Vehicle v = inv.getArgument(0);
                    v.setId(100L);
                    return v;
                });

        UserDetails principal = org.springframework.security.core.userdetails.User
                .withUsername("data").password("x").roles("USER").build();

        ResponseEntity<?> response = controller.create(req, principal);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        VehicleResponse body = (VehicleResponse) response.getBody();
        assertThat(body.getId()).isEqualTo(100L);
        assertThat(body.getMake()).isEqualTo("Ford");
        assertThat(body.getModel()).isEqualTo("Fiesta");
        assertThat(body.getYear()).isEqualTo(2020);
        assertThat(body.getSubmitterUsername()).isEqualTo("data");
    }

    private static User user(Long id, String username, Role role) {
        User u = new User();
        u.setId(id);
        u.setUsername(username);
        u.setPassword("{bcrypt}hash");
        u.setRole(role);
        return u;
    }

    private static Vehicle vehicle(Long id, String make, String model, Integer year, User submitter) {
        Vehicle v = new Vehicle();
        v.setId(id);
        v.setMake(make);
        v.setModel(model);
        v.setYear(year);
        v.setSubmitter(submitter);
        return v;
    }
}
