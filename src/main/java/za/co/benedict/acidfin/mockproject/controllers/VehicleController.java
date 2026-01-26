package za.co.benedict.acidfin.mockproject.controllers;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import za.co.benedict.acidfin.mockproject.user.User;
import za.co.benedict.acidfin.mockproject.user.UserRepository;
import za.co.benedict.acidfin.mockproject.vehicle.Vehicle;
import za.co.benedict.acidfin.mockproject.vehicle.VehicleForm;
import za.co.benedict.acidfin.mockproject.vehicle.VehicleRepository;

import java.time.Year;
import java.util.List;

@Controller
@RequestMapping
public class VehicleController {

    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;

    public VehicleController(VehicleRepository vehicleRepository, UserRepository userRepository) {
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
    }

    @ModelAttribute("vehicleForm")
    public VehicleForm vehicleForm() {
        return new VehicleForm();
    }

    @PostMapping("/vehicles")
    public String addVehicle(@Valid VehicleForm vehicleForm,
                             BindingResult bindingResult,
                             @AuthenticationPrincipal UserDetails userDetails,
                             Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        // Allow one-year into the future
        int nextYear = Year.now().getValue() + 1;
        if (vehicleForm.getYear() != null && (vehicleForm.getYear() < 1800 || vehicleForm.getYear() > nextYear)) {
            bindingResult.rejectValue("year", "year.invalid", "Year must be between 1800 and " + nextYear);
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("username", userDetails.getUsername());
            populateVehiclesForCurrentUser(userDetails, model);
            return "vehicles"; // we stay on same page but refresh to show new entry
        }

        User submitter = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();

        String make = vehicleForm.getMake().trim();
        String modelText = vehicleForm.getModel().trim();
        Integer year = vehicleForm.getYear();

        // avoid duplicates from the same user
        boolean alreadySubmitted = vehicleRepository.existsByMakeAndModelAndYearAndSubmitter_Id(make, modelText, year, submitter.getId());
        if (alreadySubmitted) {
            bindingResult.reject("vehicle.duplicate",
                    "This exact vehicle is already registered by you. Change at least one field.");
            model.addAttribute("username", userDetails.getUsername());
            populateVehiclesForCurrentUser(userDetails, model);
            return "vehicles";
        }

        Vehicle v = new Vehicle();
        v.setMake(make);
        v.setModel(modelText);
        v.setYear(year);
        v.setSubmitter(submitter);

        try {
            vehicleRepository.save(v);
        } catch (DataIntegrityViolationException ex) {
            bindingResult.reject("vehicle.duplicate",
                    "This exact vehicle is already registered by you. Change at least one field.");
            model.addAttribute("username", userDetails.getUsername());
            populateVehiclesForCurrentUser(userDetails, model);
            return "vehicles";
        }

        return "redirect:/vehicles/all";
    }

    @GetMapping("/vehicles/all")
    public String listVehicles(Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        String username = authentication.getName();
        model.addAttribute("username", username);

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        model.addAttribute("isAdmin", isAdmin);
        List<Vehicle> vehicles;
        if (isAdmin) {
            vehicles = vehicleRepository.findAll();
        } else {
            User user = userRepository.findByUsername(username).orElseThrow();
            vehicles = vehicleRepository.findBySubmitter_Id(user.getId());
        }
        model.addAttribute("vehicles", vehicles);
        return "vehicles";
    }

    private void populateVehiclesForCurrentUser(UserDetails userDetails, Model model) {
        String username = userDetails.getUsername();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        model.addAttribute("isAdmin", isAdmin);
        List<Vehicle> vehicles;
        if (isAdmin) {
            vehicles = vehicleRepository.findAll();
        } else {
            User user = userRepository.findByUsername(username).orElseThrow();
            vehicles = vehicleRepository.findBySubmitter_Id(user.getId());
        }
        model.addAttribute("vehicles", vehicles);
    }
}
