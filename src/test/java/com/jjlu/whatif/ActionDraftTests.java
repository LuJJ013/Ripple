package com.jjlu.whatif;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jjlu.whatif.simulation.PathEngine.Decision;
import com.jjlu.whatif.simulation.PathEngine.Option;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static com.jjlu.whatif.ActionDraft.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ActionDraftTests {
    private static final ObjectMapper JSON=new ObjectMapper();
    private static final String SCENE="如果空闲被临时安排打断，你最想保住哪一步？";
    private static final List<Recent> HISTORY=List.of(new Recent(1,"第一步"),new Recent(2,"确定方向"));
    private static final List<Option> STANDARD=List.of(
            new Option("TRY","按现有条件试一次","消耗精力"),
            new Option("WAIT","先补短板，晚一点再试","延后检验"),
            new Option("REST","先歇一歇","恢复精力"));
    private static final List<Option> EXTENDED=Stream.concat(STANDARD.stream(),Stream.of(
            new Option("PAIR","找一位同伴一起试","花时间交流"),
            new Option("TOOLS","使用额外的工具或资料","花 1 点模拟预算"))).toList();

    private Request request(String text,List<Option> options){
        return new Request(new Decision(3,"日程照常","要如何安排？",options),HISTORY,text,true);
    }

    private Proposal assistant(Request r,String id,String scene){
        var response=JSON.createObjectNode().put("scene",scene).put("optionId",id);
        return adapt(r,response);
    }

    @Test void localMatchesOnlyUnambiguousCurrentActions(){
        assertEquals("REST",local(request("我先休息一下",STANDARD)).optionId());
        assertEquals("TRY",local(request("直接试一次",STANDARD)).optionId());
        assertEquals("WAIT",local(request("先补短板",STANDARD)).optionId());
        for(var text:List.of("我不休息","我想休息，还是试试？","我想休息也想挑战","随便","我想花钱买资料","找人一起试"))
            assertNull(local(request(text,STANDARD)).optionId());
        var choices=List.of(new Option("A","考研","专心练习"),new Option("B","求职","梳理经验"));
        assertEquals("A",local(request("打算先读研",choices)).optionId());
        assertEquals("B",local(request("我想找工作",choices)).optionId());
        assertEquals("B",local(request("我选方向 B",choices)).optionId());
        assertEquals("B",local(request("我想走方向 B",choices)).optionId());
        assertEquals("A",local(request("我选择路线 a！",choices)).optionId());
        assertEquals("WAIT",local(request("选项 B",STANDARD)).optionId());
        assertNull(local(request("选项 D",EXTENDED)).optionId());
        assertNull(local(request("选项 E",EXTENDED)).optionId());
        assertNull(local(request("我选方向 C",choices)).optionId());
        assertNull(local(request("考研和求职",choices)).optionId());
        assertNull(local(request("考研",List.of(new Option("A","在家考研","集中"),
                new Option("B","在校考研","灵活")))).optionId());
    }

    @Test void modelCannotAuthorizeCostsMeetingsOrResolveAmbiguity(){
        assertEquals("PAIR",local(request("找同伴一起做",EXTENDED)).optionId());
        assertEquals("TOOLS",local(request("买些资料",EXTENDED)).optionId());
        for(var id:List.of("AUTO","REST","TOOLS","PAIR","A","SUCCESS")){
            var p=assistant(request("我先试一次",EXTENDED),id,SCENE);
            assertFalse(p.ai());
            assertEquals("TRY",p.optionId());
        }
        for(var id:List.of("TOOLS","PAIR"))
            assertNull(assistant(request("改变节奏",EXTENDED),id,SCENE).optionId());
        assertNull(assistant(request("找同伴一起做",STANDARD),"TRY",SCENE).optionId());
        assertNull(assistant(request("歇歇还是试试",STANDARD),"TRY",SCENE).optionId());
        assertNull(assistant(request("随便",STANDARD),"TRY",SCENE).optionId());
        assertNull(assistant(request("我想保证一定成功",STANDARD),"TRY",SCENE).optionId());
        assertNull(assistant(request("",STANDARD),"TRY",SCENE).optionId());
    }

    @Test void optionalSceneIsHypotheticalAndNeverAnOutcome(){
        var r=request("挤出一点时间把手上的事做完",STANDARD);
        assertEquals(new Proposal(SCENE,"TRY",true),assistant(r,"TRY",SCENE));
        assertEquals(new Proposal(SCENE,null,true),assistant(request("",STANDARD),null,SCENE));
        var extra=JSON.createObjectNode().put("scene",SCENE).put("optionId","TRY").put("energy",100);
        assertEquals(local(r),adapt(r,extra));
        for(var scene:List.of("你已经拿到了录用通知。","如果你认识了新的同伴，你会选什么？",
                "如果你已经成功获得录取，你想做什么？","如果要花钱购买资料，你会选什么？",
                "如果你很忙？你还打算做什么？","如果"+"很".repeat(110)+"忙？"))
            assertFalse(assistant(r,"TRY",scene).ai());
    }

    @Test void rejectsInvalidPayloadAndFallsBackWithoutCredentials(){
        var controller=new OriginController(JSON,"unused","");
        var r=request("我先休息",STANDARD);
        assertEquals(local(r),controller.action(r));
        for(var text:List.of("密码不要外发","我的号码是 138 0000 0000","联系 test@example.invalid", "１２３４５６７８９０１"))
            assertFalse(request(text,STANDARD).shareable());
        assertFalse(request("要".repeat(181),STANDARD).valid());
        assertFalse(request("",List.of(STANDARD.get(0),STANDARD.get(0))).valid());
        assertFalse(request("",List.of(new Option("A","读研","读书"),STANDARD.get(1))).valid());
        assertFalse(new Request(r.decision(),List.of(new Recent(4,"来自未来")),"",true).valid());
        var longChoice=new Decision(3,"正常","问".repeat(240),List.of(
                new Option("A","甲".repeat(32),"保留余量"),new Option("B","乙".repeat(32),"集中投入")));
        assertTrue(new Request(longChoice,HISTORY,"我选方向 A",false).valid());
        var invalid=new Request(null,HISTORY,"",true);
        assertEquals(400,assertThrows(ResponseStatusException.class,()->controller.action(invalid)).getStatusCode().value());
    }

    @Test void matchesLocallyWithoutSendingAndRestrictsTheModelPayload() throws Exception {
        var controller=new OriginController(JSON,"unused","test");
        var builder=RestClient.builder().baseUrl("http://127.0.0.1");
        var server=MockRestServiceServer.bindTo(builder).build();
        ReflectionTestUtils.setField(controller,"client",builder.build());
        var r=request("我先休息",STANDARD);
        assertEquals(local(r),controller.action(new Request(r.decision(),HISTORY,r.text(),false)));
        var hidden=new Request(r.decision(),List.of(new Recent(2,"我的密码")),r.text(),true);
        assertEquals(local(hidden),controller.action(hidden));

        var message=Map.of("content",JSON.writeValueAsString(Map.of("scene",SCENE,"optionId","REST")));
        var output=JSON.writeValueAsString(Map.of("choices",List.of(Map.of("message",message))));
        server.expect(requestTo("http://127.0.0.1/chat/completions")).andExpect(req->{
            var body=((org.springframework.mock.http.client.MockClientHttpRequest)req).getBodyAsBytes();
            var sent=JSON.readTree(JSON.readTree(body).at("/messages/1/content").asText());
            assertEquals(JSON.valueToTree(Map.of("text",r.text(),"recent",HISTORY,"decision",r.decision())),sent);
        }).andRespond(withSuccess(output,MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://127.0.0.1/chat/completions")).andRespond(withServerError());
        assertEquals(new Proposal(SCENE,"REST",true),controller.action(r));
        assertEquals(local(r),controller.action(r));
        server.verify();
    }

    @Test void endpointRejectsInvalidRequestsAndOnlyReturnsAProposal() throws Exception {
        var mvc=MockMvcBuilders.standaloneSetup(new OriginController(JSON,"unused","")).build();
        var r=request("我想先休息一阵",STANDARD);
        mvc.perform(post("/api/origin/action").contentType(MediaType.APPLICATION_JSON).content(JSON.writeValueAsBytes(r)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ai").value(false))
                .andExpect(jsonPath("$.optionId").value("REST")).andExpect(jsonPath("$.scene").isString())
                .andExpect(jsonPath("$.text").doesNotExist()).andExpect(jsonPath("$.answers").doesNotExist());
        mvc.perform(post("/api/origin/action").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}
