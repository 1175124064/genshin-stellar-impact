package com.anime.battle.mapper;

import com.anime.battle.entity.WeaponTemplatePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WeaponTemplateMapper {
    List<WeaponTemplatePO> selectAll();
    WeaponTemplatePO selectById(@Param("id") Long id);
    WeaponTemplatePO selectByCode(@Param("code") String code);
}
