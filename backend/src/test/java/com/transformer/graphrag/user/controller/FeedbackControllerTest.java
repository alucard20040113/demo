package com.transformer.graphrag.user.controller;

import com.transformer.graphrag.auth.JwtInterceptor;
import com.transformer.graphrag.model.entity.SysUser;
import com.transformer.graphrag.model.entity.UserFeedback;
import com.transformer.graphrag.user.mapper.SysUserMapper;
import com.transformer.graphrag.user.mapper.UserFeedbackMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FeedbackControllerTest {

    @Test
    void shouldSubmitUserFeedback() {
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        UserFeedbackMapper userFeedbackMapper = mock(UserFeedbackMapper.class);

        when(sysUserMapper.selectById(1001L)).thenReturn(SysUser.builder()
                .id(1001L)
                .username("rookie")
                .status(1)
                .build());

        FeedbackController controller = new FeedbackController(sysUserMapper, userFeedbackMapper);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(JwtInterceptor.REQUEST_USER_ID, "1001");

        Map<String, Object> response = controller.submitFeedback(
                request,
                new FeedbackController.SubmitFeedbackRequest(
                        "功能建议",
                        "建议增加图谱节点高亮说明",
                        "rookie@example.com"
                )
        );

        assertThat(response).containsEntry("code", 200);
        assertThat(response).containsEntry("msg", "success");
        verify(userFeedbackMapper).insert(argThat((UserFeedback feedback) ->
                feedback.getUserId().equals(1001L)
                        && feedback.getUsername().equals("rookie")
                        && feedback.getFeedbackType().equals("功能建议")
                        && feedback.getContent().contains("图谱节点高亮说明")
        ));
    }
}
