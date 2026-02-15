package com.anime.battle.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CharacterLevelConfigMapper {
    Integer selectExpToNext(@Param("level") int level);
}
