package BibliotecaAPI_spring.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record LivroDTO(@NotBlank String titulo, @NotBlank String autor, @NotBlank @Pattern (regexp = "^\\d{3}-\\d-\\d{2}-\\d{6}-\\d$", message = "ISBN deve seguir o formato 000-0-00-000000-0") String isbn, @Positive int quantidadeDisponivel) {

}
