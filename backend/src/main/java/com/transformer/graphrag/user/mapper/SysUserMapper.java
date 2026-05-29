package com.transformer.graphrag.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.transformer.graphrag.model.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    @Select("""
            SELECT id, username, password, email, phone, status, role, create_time, update_time
            FROM sys_user
            WHERE username = #{username}
            LIMIT 1
            """)
    SysUser selectByUsername(@Param("username") String username);
}
