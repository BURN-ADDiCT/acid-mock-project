package za.co.benedict.acidfin.mockproject.vehicle;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    List<Vehicle> findBySubmitter_Id(Long submitterId);

    boolean existsByMakeAndModelAndYearAndSubmitter_Id(String make, String model, Integer year, Long submitterId);
}
