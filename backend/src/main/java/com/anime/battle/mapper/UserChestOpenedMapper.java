package com.anime.battle.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserChestOpenedMapper {
    int insert(@Param("userId") Long userId, @Param("chestId") String chestId);
    boolean exists(@Param("userId") Long userId, @Param("chestId") String chestId);
    List<String> selectChestIdsByUserId(@Param("userId") Long userId);
}
