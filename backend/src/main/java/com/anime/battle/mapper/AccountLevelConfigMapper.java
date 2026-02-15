package com.anime.battle.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AccountLevelConfigMapper {
    Integer selectExpToNext(@Param("level") int level);
}
