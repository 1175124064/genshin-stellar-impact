package com.anime.battle.mapper;

import com.anime.battle.entity.MonsterDropPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 怪物掉落表 Mapper
 */
@Mapper
public interface MonsterDropMapper {

    List<MonsterDropPO> selectByMonsterId(@Param("monsterId") Long monsterId);
}
