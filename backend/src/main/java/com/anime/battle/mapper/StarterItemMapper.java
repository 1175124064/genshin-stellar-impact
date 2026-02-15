package com.anime.battle.mapper;

import com.anime.battle.entity.StarterItemPO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface StarterItemMapper {
    List<StarterItemPO> selectAll();
}
