package com.transformer.graphrag.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.transformer.graphrag.admin.dto.CreateUserRequest;
import com.transformer.graphrag.common.BusinessException;
import com.transformer.graphrag.graph.repository.GraphRepository;
import com.transformer.graphrag.model.entity.SysUser;
import com.transformer.graphrag.user.mapper.ChatHistoryMapper;
import com.transformer.graphrag.user.mapper.SysUserMapper;
import com.transformer.graphrag.user.mapper.UserFeedbackMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    private static final long DEFAULT_TOTAL_NODES = 150L;
    private static final long DEFAULT_TOTAL_RELATIONS = 320L;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("MM-dd");

    private final SysUserMapper sysUserMapper;
    private final ChatHistoryMapper chatHistoryMapper;
    private final UserFeedbackMapper userFeedbackMapper;
    private final Neo4jClient neo4jClient;
    private final GraphRepository graphRepository;

    public AdminService(SysUserMapper sysUserMapper,
                        ChatHistoryMapper chatHistoryMapper,
                        UserFeedbackMapper userFeedbackMapper,
                        Neo4jClient neo4jClient,
                        GraphRepository graphRepository) {
        this.sysUserMapper = sysUserMapper;
        this.chatHistoryMapper = chatHistoryMapper;
        this.userFeedbackMapper = userFeedbackMapper;
        this.neo4jClient = neo4jClient;
        this.graphRepository = graphRepository;
    }

    public Map<String, Object> getDashboardStats() {
        long totalUsers = sysUserMapper.selectCount(null);
        long totalChats = chatHistoryMapper.selectCount(null);

        long totalNodes = queryNeo4jCount("MATCH (n) RETURN count(n) AS total", DEFAULT_TOTAL_NODES);
        long totalRelations = queryNeo4jCount("MATCH ()-[r]->() RETURN count(r) AS total", DEFAULT_TOTAL_RELATIONS);

        return Map.of(
                "totalUsers", totalUsers,
                "totalChats", totalChats,
                "totalNodes", totalNodes,
                "totalRelations", totalRelations,
                "chatTrend", buildTrendData()
        );
    }

    public Map<String, Object> getUsers(int page, int size) {
        Page<SysUser> requestPage = Page.of(page, size);
        Page<SysUser> resultPage = sysUserMapper.selectPage(
                requestPage,
                new QueryWrapper<SysUser>().orderByDesc("create_time")
        );

        List<Map<String, Object>> records = resultPage.getRecords().stream()
                .map(this::toUserView)
                .toList();

        return Map.of(
                "records", records,
                "total", resultPage.getTotal(),
                "page", resultPage.getCurrent(),
                "size", resultPage.getSize(),
                "pages", resultPage.getPages()
        );
    }

    public boolean updateUserStatus(Long userId, Integer status) {
        int updated = sysUserMapper.update(
                null,
                new UpdateWrapper<SysUser>()
                        .eq("id", userId)
                        .set("status", status)
        );
        return updated > 0;
    }

    public boolean updateUserRole(Long userId, String role) {
        int updated = sysUserMapper.update(
                null,
                new UpdateWrapper<SysUser>()
                        .eq("id", userId)
                        .set("role", role)
        );
        return updated > 0;
    }

    public Map<String, Object> createUser(CreateUserRequest request) {
        String username = normalizeRequired(request.username(), "用户名不能为空");
        String password = normalizeRequired(request.password(), "初始密码不能为空");
        String role = normalizeRole(request.role());
        Integer status = request.status();

        if (status == null || (status != 0 && status != 1)) {
            throw new IllegalArgumentException("用户状态只能为 0 或 1");
        }

        SysUser existing = sysUserMapper.selectByUsername(username);
        if (existing != null) {
            throw new BusinessException("用户名已存在，请更换后重试");
        }

        LocalDateTime now = LocalDateTime.now();
        SysUser entity = SysUser.builder()
                .username(username)
                .password(password)
                .role(role)
                .email(normalizeOptional(request.email()))
                .phone(normalizeOptional(request.phone()))
                .status(status)
                .createTime(now)
                .updateTime(now)
                .build();

        int inserted;
        try {
            inserted = sysUserMapper.insert(entity);
        } catch (DuplicateKeyException ex) {
            throw mapDuplicateKeyException(ex);
        }
        if (inserted <= 0) {
            throw new BusinessException("用户创建失败，请稍后重试");
        }

        return toUserView(entity);
    }

    public Map<String, Object> getAuditLogs(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.max(size, 1);
        long total = chatHistoryMapper.selectCount(null);
        long offset = (long) (safePage - 1) * safeSize;
        long pages = total == 0 ? 0 : (total + safeSize - 1) / safeSize;

        List<Map<String, Object>> records = chatHistoryMapper.selectAuditLogs(offset, safeSize);

        return Map.of(
                "records", records,
                "total", total,
                "page", safePage,
                "size", safeSize,
                "pages", pages
        );
    }

    public Map<String, Object> getFeedbackList(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.max(size, 1);
        long total = userFeedbackMapper.selectCount(null);
        long offset = (long) (safePage - 1) * safeSize;
        long pages = total == 0 ? 0 : (total + safeSize - 1) / safeSize;

        List<Map<String, Object>> records = userFeedbackMapper.selectFeedbackPage(offset, safeSize);

        return Map.of(
                "records", records,
                "total", total,
                "page", safePage,
                "size", safeSize,
                "pages", pages
        );
    }

    private Map<String, Object> toUserView(SysUser user) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", user.getId());
        view.put("username", safe(user.getUsername()));
        view.put("role", safe(user.getRole()));
        view.put("email", safe(user.getEmail()));
        view.put("phone", safe(user.getPhone()));
        view.put("status", user.getStatus());
        view.put("createTime", user.getCreateTime() == null ? "" : user.getCreateTime().toString());
        return view;
    }

    private List<Map<String, Object>> buildTrendData() {
        LocalDate today = LocalDate.now();
        Map<String, Integer> actualCounts = new HashMap<>();

        for (Map<String, Object> row : chatHistoryMapper.selectRecentTrend()) {
            actualCounts.put(String.valueOf(row.get("date")), Integer.parseInt(String.valueOf(row.get("count"))));
        }

        return java.util.stream.IntStream.rangeClosed(0, 6)
                .mapToObj(index -> {
                    LocalDate date = today.minusDays(6L - index);
                    String key = DATE_FORMATTER.format(date);
                    return trendItem(date, actualCounts.getOrDefault(key, 0));
                })
                .toList();
    }

    private Map<String, Object> trendItem(LocalDate date, int count) {
        return Map.of(
                "date", DATE_FORMATTER.format(date),
                "count", count
        );
    }

    private long queryNeo4jCount(String cypher, long fallbackValue) {
        try {
            return neo4jClient.query(cypher)
                    .fetchAs(Long.class)
                    .mappedBy((typeSystem, record) -> record.get("total").asLong())
                    .one()
                    .orElse(fallbackValue);
        } catch (Exception ex) {
            // Keep demo dashboard stable even if Neo4j is temporarily unavailable.
            return fallbackValue;
        }
    }

    private String safe(String value) {
        return StringUtils.hasText(value) ? value : "";
    }

    private String normalizeRequired(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private String normalizeOptional(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String normalizeRole(String role) {
        if (!StringUtils.hasText(role)) {
            throw new IllegalArgumentException("用户角色不能为空");
        }

        String normalized = role.trim().toUpperCase();
        if (!"USER".equals(normalized) && !"ADMIN".equals(normalized)) {
            throw new IllegalArgumentException("用户角色仅支持 USER 或 ADMIN");
        }
        return normalized;
    }

    private BusinessException mapDuplicateKeyException(DuplicateKeyException ex) {
        String message = ex.getMessage();
        if (message != null) {
            if (message.contains("uk_sys_user_email")) {
                return new BusinessException("邮箱已被占用，请更换后重试");
            }
            if (message.contains("uk_sys_user_phone")) {
                return new BusinessException("手机号已被占用，请更换后重试");
            }
            if (message.contains("uk_sys_user_username")) {
                return new BusinessException("用户名已存在，请更换后重试");
            }
        }
        return new BusinessException("用户创建失败，请检查账号信息是否重复");
    }
}
