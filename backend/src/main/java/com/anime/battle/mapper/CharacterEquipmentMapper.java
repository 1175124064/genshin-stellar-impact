package com.anime.battle.mapper;

import com.anime.battle.entity.CharacterEquipmentPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CharacterEquipmentMapper {
    int insert(CharacterEquipmentPO po);
    int update(CharacterEquipmentPO po);
    CharacterEquipmentPO selectByPlayerCharacterId(@Param("playerCharacterId") Long playerCharacterId);
}
