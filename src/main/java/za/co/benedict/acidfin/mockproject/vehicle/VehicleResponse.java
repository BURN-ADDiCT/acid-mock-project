package za.co.benedict.acidfin.mockproject.vehicle;

public class VehicleResponse {
    private Long id;
    private String make;
    private String model;
    private Integer year;
    private String submitterUsername;

    public VehicleResponse() {}

    public VehicleResponse(Long id, String make, String model, Integer year, String submitterUsername) {
        this.id = id;
        this.make = make;
        this.model = model;
        this.year = year;
        this.submitterUsername = submitterUsername;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getSubmitterUsername() {
        return submitterUsername;
    }

    public void setSubmitterUsername(String submitterUsername) {
        this.submitterUsername = submitterUsername;
    }

    public static VehicleResponse fromEntity(Vehicle v) {
        return new VehicleResponse(
                v.getId(),
                v.getMake(),
                v.getModel(),
                v.getYear(),
                v.getSubmitter() != null ? v.getSubmitter().getUsername() : null
        );
    }
}
