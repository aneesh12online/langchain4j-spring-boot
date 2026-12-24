package com.example.fernhill.structured;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TicketController {

    private final TicketExtractor extractor;

    TicketController(TicketExtractor extractor) {
        this.extractor = extractor;
    }

    @PostMapping("/tickets")
    @ResponseStatus(HttpStatus.CREATED)
    RepairTicket create(@RequestBody String email) {
        return extractor.extract(email);
    }
}
