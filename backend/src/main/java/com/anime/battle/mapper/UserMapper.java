package com.anime.battle.mapper;

import com.anime.battle.entity.UserPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户表 Mapper
 */
@Mapper
public interface UserMapper {

    int insert(UserPO user);

    UserPO selectByUsername(@Param("username") String username);

    UserPO selectById(@Param("id") Long id);
}
