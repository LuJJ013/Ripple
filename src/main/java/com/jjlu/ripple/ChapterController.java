package com.jjlu.ripple;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chapter")
public class ChapterController {
    public record Request(List<String> actions) {}

    @PostMapping("/last-bus")
    public Monday.View replay(@RequestBody Request request) {
        return Monday.replay(request.actions());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String,String> reject() {
        return Map.of("message","无法按这个顺序重演这一天。上一幕仍然保留。");
    }
}
