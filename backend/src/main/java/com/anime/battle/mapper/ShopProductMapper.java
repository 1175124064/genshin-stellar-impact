package com.anime.battle.mapper;

import com.anime.battle.entity.ShopProductPO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ShopProductMapper {

    List<ShopProductPO> selectAll();

    ShopProductPO selectById(Integer id);
}
