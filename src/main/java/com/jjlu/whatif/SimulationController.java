package com.jjlu.whatif;

import com.jjlu.whatif.simulation.Origin;
import com.jjlu.whatif.simulation.LifeEngine;
import com.jjlu.whatif.simulation.Conditions;
import com.jjlu.whatif.simulation.Simulation;
import com.jjlu.whatif.simulation.PathEngine;
import com.jjlu.whatif.simulation.Scenario;
import com.jjlu.whatif.simulation.Directions;
import com.jjlu.whatif.simulation.Outlook;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;
import java.util.Map;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/simulation")
public class SimulationController {
    private final Simulation engine = new Simulation();

    public record Request(Origin origin, YearMonth start, Long seed, int through, Integer years) {}

    public record Scenes(Scenario suggested, List<Scenario.Info> options, Map<Scenario, Directions> directions) {}

    @PostMapping("/v4/scenarios")
    public Scenes scenarios(@RequestBody Origin origin) {
        if (!origin.valid()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var directions = new java.util.EnumMap<Scenario,Directions>(Scenario.class);
        for (var scene : Scenario.values()) directions.put(scene, Directions.suggest(scene, origin));
        return new Scenes(Scenario.suggest(origin), Arrays.stream(Scenario.values()).map(Scenario::info).toList(), directions);
    }

    public record PathRequest(Request journey, PathEngine.Plan plan, boolean manual) {}

    @PostMapping("/v4/play")
    public PathEngine.Result playPath(@RequestBody PathRequest input) {
        var request = input.journey();
        if (request == null || input.plan() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        int years = validate(request);
        try {
            return new PathEngine().play(new Simulation.Journey(request.origin(), request.start(), request.seed()),
                    input.plan(), request.through(), years, input.manual());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    public record Experiment(PathRequest base, String alternative) {}

    @PostMapping("/v4/outlook")
    public Outlook.Report outlook(@RequestBody Experiment input) {
        var base = input.base();
        if (base == null || base.journey() == null || base.plan() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var request = base.journey();
        int years = validate(request);
        try {
            return new Outlook().compare(new Simulation.Journey(request.origin(), request.start(), request.seed()),
                    base.plan(), request.through(), years, input.alternative());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/v1/replay")
    public Simulation.Timeline legacy(@RequestBody Request input) {
        return run(input, true);
    }

    @PostMapping("/v2/replay")
    public Simulation.Timeline replay(@RequestBody Request input) {
        return run(input, false);
    }

    @PostMapping("/v3/replay")
    public LifeEngine.Timeline dynamic(@RequestBody Request input) {
        int years = validate(input);
        var journey = new Simulation.Journey(input.origin(), input.start(), input.seed());
        return new LifeEngine().replay(journey, input.through(), years);
    }

    public record PlayRequest(Request journey, int interactiveFrom, boolean manual, Map<Integer,String> answers, Conditions conditions) {}

    @PostMapping("/v3/play")
    public LifeEngine.Timeline play(@RequestBody PlayRequest request) {
        var input = request.journey();
        if (input == null || request.answers() == null || request.interactiveFrom() > input.through())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        int years = validate(input);
        var journey = new Simulation.Journey(input.origin(), input.start(), input.seed());
        try {
            return new LifeEngine().play(journey, input.through(), years, request.interactiveFrom(),
                    request.manual(), request.answers(), request.conditions());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    private int validate(Request input) {
        int years = input.years() == null ? Simulation.DEFAULT_YEARS : input.years();
        if (years < 1 || years > Simulation.MAX_YEARS
                || input.origin() == null || !input.origin().valid() || input.start() == null
                || input.start().getYear() < 1 || input.start().getYear() > 9999 - years
                || input.seed() == null || input.through() < 1 || input.through() > years * 12) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return years;
    }

    private Simulation.Timeline run(Request input, boolean legacy) {
        int years = validate(input);
        var journey = new Simulation.Journey(input.origin(), input.start(), input.seed());
        return legacy ? engine.legacy(journey, input.through(), years)
                : engine.replay(journey, input.through(), years);
    }
}
