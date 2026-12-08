package tn.fixmycity.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;
import tn.fixmycity.report.model.Category;

@Getter @Setter
public class ReportForm {
    @NotNull(message = "Choose a category")
    private Category category;
    @NotBlank @Size(min = 5, max = 140)
    private String title;
    @NotBlank @Size(min = 10, max = 2000)
    private String description;
    @NotBlank(message = "Choose a governorate")
    private String governorate;
    @NotBlank @Size(max = 100)
    private String delegation;
    @NotBlank @Size(max = 100)
    private String neighborhood;
    @Size(max = 150)
    private String street;
    private Double latitude;
    private Double longitude;
    private MultipartFile photo;
}
