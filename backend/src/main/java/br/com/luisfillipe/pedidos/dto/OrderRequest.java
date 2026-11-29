package br.com.luisfillipe.pedidos.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record OrderRequest(
    @NotNull @Positive Long customerId,
    @NotEmpty @Size(max = 50) List<@Valid OrderLineRequest> items
) {}
