package com.example.fernhill.structured;

import com.fasterxml.jackson.annotation.JsonProperty;
import dev.langchain4j.model.output.structured.Description;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@Description("a repair ticket for the workshop")
public record RepairTicket(

        @JsonProperty(required = true)
        @Description("make and model of the bike, for example: Fernhill Tourer")
        @NotBlank String bike,

        @JsonProperty(required = true)
        @Description("one entry per problem, in the customer's words")
        @NotEmpty List<@NotBlank String> problems,

        @JsonProperty(required = true)
        @NotNull Urgency urgency,

        @Description("estimated workshop time in minutes, between 15 and 480; leave out if unclear")
        @Min(15) @Max(480) Integer estimatedMinutes) {

    public enum Urgency { SAFETY, SOON, WHENEVER }
}
