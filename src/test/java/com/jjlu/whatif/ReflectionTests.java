package com.jjlu.whatif;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static com.jjlu.whatif.Reflection.*;

class ReflectionTests {
    private final ObjectMapper mapper=new ObjectMapper();
    private final Request input=new Request("你做了什么？",List.of(
            List.of(new Entry(2,"我先做了一次尝试。")),List.of(new Entry(4,"我选择休息。"))));

    @Test void checksSourceMonthsSeparately() throws Exception {
        assertTrue(input.valid());
        String response="""
              {"letters":[{"body":"我试过一次。","months":[2]},{"body":"我休息了。","months":[4]}]}
              """;
        assertEquals(2,Reflection.read(input,mapper.readTree(response)).size());
        for(var bad:List.of("[2]","[4,4]","[]","[\"4\"]","[124]","[4.5]")) {
            var result=mapper.readTree(response.replace("[4]",bad));
            assertThrows(IllegalArgumentException.class,()->Reflection.read(input,result));
        }
    }

    @Test void checksMonthsMentionedOutsideTheReferenceList() throws Exception {
        var single=new Request("当时呢？",List.of(List.of(new Entry(2,"a"),new Entry(4,"b"))));
        var response="""
                {"letters":[{"body":"第 2 个月开始，第4个月回顾。","months":[4]}]}
                """;
        assertEquals(List.of(2,4),Reflection.read(single,mapper.readTree(response)).get(0).months());
        var invented=mapper.readTree(response.replace("第 2 个月","第9月"));
        assertThrows(IllegalArgumentException.class,()->Reflection.read(single,invented));
    }

    @Test void refusesOversizedPromptsAndHandlesNoKey() {
        var c=new OriginController(mapper,"unset","");
        assertEquals(503,assertThrows(ResponseStatusException.class,()->c.reflect(input)).getStatusCode().value());
        assertFalse(new Request(" ",input.paths()).valid());
        assertFalse(new Request("?".repeat(201),input.paths()).valid());
        assertFalse(new Request("?",List.of(List.of(new Entry(1,"x".repeat(321))))).valid());
        assertFalse(new Request("?",List.of(List.of(new Entry(2,"a"),new Entry(2,"b")))).valid());
    }
}
