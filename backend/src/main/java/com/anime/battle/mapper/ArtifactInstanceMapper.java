package com.anime.battle.mapper;

import com.anime.battle.entity.ArtifactInstancePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ArtifactInstanceMapper {
    int insert(ArtifactInstancePO po);
    ArtifactInstancePO selectById(@Param("id") Long id);
    List<ArtifactInstancePO> selectByUserId(@Param("userId") Long userId);
    int deleteById(@Param("id") Long id);
}
