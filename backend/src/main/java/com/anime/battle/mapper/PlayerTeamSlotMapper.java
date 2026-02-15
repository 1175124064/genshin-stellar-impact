package com.anime.battle.mapper;

import com.anime.battle.entity.PlayerTeamSlotPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PlayerTeamSlotMapper {

    List<PlayerTeamSlotPO> selectByUserId(@Param("userId") Long userId);

    int replaceSlot(@Param("userId") Long userId, @Param("slotIndex") int slotIndex, @Param("playerCharacterId") Long playerCharacterId);

    int deleteByUserId(@Param("userId") Long userId);
}
