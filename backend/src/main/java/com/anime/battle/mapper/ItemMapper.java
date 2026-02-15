package com.anime.battle.mapper;

import com.anime.battle.entity.ItemPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ItemMapper {

    ItemPO selectById(@Param("id") String id);

    List<ItemPO> selectAll();
}
