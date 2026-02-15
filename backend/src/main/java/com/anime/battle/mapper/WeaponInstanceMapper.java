package com.anime.battle.mapper;

import com.anime.battle.entity.WeaponInstancePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WeaponInstanceMapper {
    int insert(WeaponInstancePO po);
    WeaponInstancePO selectById(@Param("id") Long id);
    List<WeaponInstancePO> selectByUserId(@Param("userId") Long userId);
    int deleteById(@Param("id") Long id);
}
