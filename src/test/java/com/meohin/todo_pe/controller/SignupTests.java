package com.meohin.todo_pe.controller;

import com.meohin.todo_pe.config.SecurityConfig;
import com.meohin.todo_pe.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class SignupTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @Test
    void 비로그인_사용자가_가입_화면을_볼_수_있다() throws Exception {
        mockMvc.perform(get("/signup")).andExpect(status().isOk());
    }

    @Test
    void 비밀번호_확인이_다르면_가입_화면에_오류를_표시한다() throws Exception {
        mockMvc.perform(post("/signup").with(csrf())
                        .param("inputUserId", "tester")
                        .param("inputPW", "Passw0rd!")
                        .param("confirmPW", "Different1!")
                        .param("inputEmail", "tester@example.com"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("userVO", "confirmPW"));
    }

    @Test
    void 할_일_목록은_여전히_로그인이_필요하다() throws Exception {
        mockMvc.perform(get("/task/list")).andExpect(redirectedUrlPattern("**/login"));
    }
}
