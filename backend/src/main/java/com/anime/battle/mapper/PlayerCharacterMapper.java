package com.anime.battle.mapper;

import com.anime.battle.entity.PlayerCharacterPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PlayerCharacterMapper {

    List<PlayerCharacterPO> selectByUserId(@Param("userId") Long userId);

    PlayerCharacterPO selectByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);

    int insert(PlayerCharacterPO po);

    int updateLevelExp(PlayerCharacterPO po);
}
