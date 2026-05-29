package com.transformer.graphrag.user.controller;

import com.transformer.graphrag.auth.JwtInterceptor;
import com.transformer.graphrag.model.entity.SysUser;
import com.transformer.graphrag.model.entity.UserFeedback;
import com.transformer.graphrag.user.mapper.SysUserMapper;
import com.transformer.graphrag.user.mapper.UserFeedbackMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/user/feedback")
public class FeedbackController {

    private final SysUserMapper sysUserMapper;
    private final UserFeedbackMapper userFeedbackMapper;

    public FeedbackController(SysUserMapper sysUserMapper, UserFeedbackMapper userFeedbackMapper) {
        this.sysUserMapper = sysUserMapper;
        this.userFeedbackMapper = userFeedbackMapper;
    }

    @PostMapping
    public Map<String, Object> submitFeedback(HttpServletRequest request,
                                              @Valid @RequestBody SubmitFeedbackRequest body) {
        Long userId = Long.valueOf(String.valueOf(request.getAttribute(JwtInterceptor.REQUEST_USER_ID)));
        SysUser user = sysUserMapper.selectById(userId);
        String username = user != null && user.getUsername() != null ? user.getUsername() : ("user-" + userId);

        UserFeedback feedback = UserFeedback.builder()
                .userId(userId)
                .username(username)
                .feedbackType(body.feedbackType().trim())
                .content(body.content().trim())
                .contact(body.contact() == null ? null : body.contact().trim())
                .createTime(LocalDateTime.now())
                .build();
        userFeedbackMapper.insert(feedback);

        return Map.of(
                "code", 200,
                "data", Map.of(
                        "saved", true,
                        "feedbackType", feedback.getFeedbackType()
                ),
                "msg", "success"
        );
    }

    public record SubmitFeedbackRequest(
            @NotBlank(message = "feedbackType must not be blank")
            String feedbackType,
            @NotBlank(message = "content must not be blank")
            String content,
            String contact
    ) {
    }
}
