package za.co.benedict.acidfin.mockproject.vehicle;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Year;

public class VehicleForm {

    @NotBlank(message = "Make is required")
    private String make;

    @NotBlank(message = "Model is required")
    private String model;

    @NotNull(message = "Year is required")
    @Min(value = 1800, message = "Year must be >= 1800")
    @Max(value = 3000, message = "Year must be reasonable") // controller will further validate against current year
    private Integer year;

    public String getMake() {
        return make;
    }

    public void setMake(String make) {
        this.make = make;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public boolean isYearInReasonableRange() {
        int nextYear = Year.now().getValue() + 1;
        return year != null && year >= 1800 && year <= nextYear;
        
    }
}
