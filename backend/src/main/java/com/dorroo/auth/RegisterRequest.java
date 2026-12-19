package com.dorroo.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RegisterRequest {
    @NotBlank
    @Size(max = 100)
    private String firstname;
    /** Optional: die App fragt nur noch nach dem Vornamen. */
    @Size(max = 100)
    private String lastname;
    @NotBlank
    @Email
    @Size(max = 254)
    private String email;
    // BCrypt berücksichtigt nur die ersten 72 Bytes
    @NotBlank
    @Size(min = 8, max = 72)
    private  String password;
}
