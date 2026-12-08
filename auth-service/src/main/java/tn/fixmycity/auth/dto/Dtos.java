package tn.fixmycity.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class Dtos {
    private Dtos() {}
    public record RegisterRequest(@NotBlank @Size(max = 100) String fullName, @NotBlank @Email String email,
                                  @NotBlank @Size(min = 8, max = 100) String password, @NotBlank String governorate) {}
    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}
    public record UserDto(Long id, String fullName, String email, String role, Long organizationId, String governorate) {}
    public record AuthResponse(String token, UserDto user) {}
}
