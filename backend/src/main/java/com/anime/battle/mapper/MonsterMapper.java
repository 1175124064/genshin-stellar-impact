package com.anime.battle.mapper;

import com.anime.battle.entity.MonsterPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 怪物表 Mapper
 */
@Mapper
public interface MonsterMapper {

    List<MonsterPO> selectAll();

    MonsterPO selectById(@Param("id") Long id);

    /** 按业务编号查询，如 enemy-001 */
    MonsterPO selectByCode(@Param("code") String code);
}
