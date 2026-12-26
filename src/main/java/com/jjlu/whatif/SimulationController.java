package com.jjlu.whatif;

import com.jjlu.whatif.simulation.Origin;
import com.jjlu.whatif.simulation.Simulation;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;

@RestController
@RequestMapping("/api/simulation/v1")
public class SimulationController {
    private final Simulation engine = new Simulation();

    public record Request(Origin origin, YearMonth start, Long seed, int through, Integer years) {}

    @PostMapping("/replay")
    public Simulation.Timeline replay(@RequestBody Request input) {
        int years = input.years() == null ? Simulation.DEFAULT_YEARS : input.years();
        if (years < 1 || years > Simulation.MAX_YEARS
                || input.origin() == null || !input.origin().valid() || input.start() == null
                || input.start().getYear() < 1 || input.start().getYear() > 9999 - years
                || input.seed() == null || input.through() < 1 || input.through() > years * 12) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return engine.replay(new Simulation.Journey(input.origin(), input.start(), input.seed()), input.through(), years);
    }
}
