package com.apitestforge.modules.testcase;

import com.apitestforge.common.GlobalExceptionHandler;
import com.apitestforge.security.JwtService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TestCaseController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class TestCaseControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TestCaseService testCaseService;

    @MockBean
    private JwtService jwtService;

    @Test
    void createCaseUnderEndpoint() throws Exception {
        TestCaseRequest request = request("登录成功");
        Mockito.when(testCaseService.create(1L, request)).thenReturn(response(10L, "登录成功", true));

        mockMvc.perform(post("/api/endpoints/1/cases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"登录成功","caseType":"POSITIVE","priority":"P0","enabled":true,
                                "requestHeadersJson":"{}","requestParamsJson":"{}","requestBodyJson":"{}",
                                "expectedStatus":200,"assertRulesJson":"[]","description":"happy path"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(10))
                .andExpect(jsonPath("$.data.name").value("登录成功"));
    }

    @Test
    void listCasesUnderEndpoint() throws Exception {
        Mockito.when(testCaseService.listByEndpoint(1L)).thenReturn(List.of(response(10L, "登录成功", true)));

        mockMvc.perform(get("/api/endpoints/1/cases"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("登录成功"));
    }

    @Test
    void toggleCaseEnabled() throws Exception {
        Mockito.when(testCaseService.setEnabled(10L, false)).thenReturn(response(10L, "登录成功", false));

        mockMvc.perform(patch("/api/cases/10/enabled?enabled=false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(false));
    }

    private TestCaseRequest request(String name) {
        return new TestCaseRequest(name, "POSITIVE", "P0", true, "{}", "{}", "{}", 200, "[]", "happy path");
    }

    private TestCaseResponse response(Long id, String name, boolean enabled) {
        return new TestCaseResponse(id, 1L, name, "POSITIVE", "P0", enabled, "{}", "{}", "{}", 200, "[]", "happy path");
    }
}
