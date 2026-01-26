package za.co.benedict.acidfin.mockproject.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import za.co.benedict.acidfin.mockproject.user.User;
import za.co.benedict.acidfin.mockproject.user.UserRepository;
import za.co.benedict.acidfin.mockproject.vehicle.Vehicle;
import za.co.benedict.acidfin.mockproject.vehicle.VehicleRepository;
import za.co.benedict.acidfin.mockproject.vehicle.VehicleRequest;
import za.co.benedict.acidfin.mockproject.vehicle.VehicleResponse;

import java.time.Year;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping(path = "/api/vehicles", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Vehicles API", description = "Operations for managing vehicles")
public class VehicleApiController {

    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;

    public VehicleApiController(VehicleRepository vehicleRepository, UserRepository userRepository) {
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
    }

    @Operation(summary = "List all vehicles (that the user can access)")
    @GetMapping("/all")
    public ResponseEntity<List<VehicleResponse>> list(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String username = authentication.getName();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        List<Vehicle> vehicles;
        if (isAdmin) {
            vehicles = vehicleRepository.findAll();
        } else {
            User user = userRepository.findByUsername(username).orElseThrow();
            vehicles = vehicleRepository.findBySubmitter_Id(user.getId());
        }
        return ResponseEntity.ok(vehicles.stream().map(VehicleResponse::fromEntity).collect(Collectors.toList()));
    }

    @Operation(summary = "Register a new vehicle")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> create(@Valid @RequestBody VehicleRequest request,
                                    @AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        int nextYear = Year.now().getValue() + 1;
        if (request.getYear() != null && (request.getYear() < 1800 || request.getYear() > nextYear)) {
            return ResponseEntity.badRequest().body("Year must be between 1800 and " + nextYear);
        }

        User submitter = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
        String make = request.getMake().trim();
        String model = request.getModel().trim();
        Integer year = request.getYear();

        boolean exists = vehicleRepository.existsByMakeAndModelAndYearAndSubmitter_Id(make, model, year, submitter.getId());
        if (exists) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Duplicate vehicle for this user");
        }

        Vehicle v = new Vehicle();
        v.setMake(make);
        v.setModel(model);
        v.setYear(year);
        v.setSubmitter(submitter);

        try {
            Vehicle saved = vehicleRepository.save(v);
            return ResponseEntity.status(HttpStatus.CREATED).body(VehicleResponse.fromEntity(saved));
        } catch (DataIntegrityViolationException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Duplicate vehicle for this user");
        }
    }
}
