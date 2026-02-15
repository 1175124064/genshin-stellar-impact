package com.anime.battle.mapper;

import com.anime.battle.entity.PlayerInventoryPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PlayerInventoryMapper {

    int insert(PlayerInventoryPO row);

    int updateQuantity(@Param("userId") Long userId, @Param("itemId") String itemId, @Param("quantity") int quantity);

    PlayerInventoryPO selectOne(@Param("userId") Long userId, @Param("itemId") String itemId);

    List<PlayerInventoryPO> selectByUserId(@Param("userId") Long userId);
}
