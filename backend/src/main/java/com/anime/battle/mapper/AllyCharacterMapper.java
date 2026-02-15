package com.anime.battle.mapper;

import com.anime.battle.entity.AllyCharacterPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 角色表（我方）Mapper
 */
@Mapper
public interface AllyCharacterMapper {

    List<AllyCharacterPO> selectAll();

    AllyCharacterPO selectById(@Param("id") Long id);

    /** 按业务编号查询，如 char-001 */
    AllyCharacterPO selectByCode(@Param("code") String code);
}
