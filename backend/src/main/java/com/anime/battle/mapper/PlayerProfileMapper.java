package com.anime.battle.mapper;

import com.anime.battle.entity.PlayerProfilePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 玩家资料 Mapper
 */
@Mapper
public interface PlayerProfileMapper {

    int insert(PlayerProfilePO profile);

    int update(PlayerProfilePO profile);

    int addMora(@Param("userId") Long userId, @Param("amount") int amount);

    int addDiamonds(@Param("userId") Long userId, @Param("amount") int amount);

    int addStoredExp(@Param("userId") Long userId, @Param("amount") int amount);

    PlayerProfilePO selectByUserId(@Param("userId") Long userId);
}
