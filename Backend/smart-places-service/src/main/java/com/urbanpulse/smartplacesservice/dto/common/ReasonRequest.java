
package com.urbanpulse.smartplacesservice.dto.common;

import jakarta.validation.constraints.*;

public record ReasonRequest(

        @NotBlank
        @Size(max = 1000)
        String reason

) {}
