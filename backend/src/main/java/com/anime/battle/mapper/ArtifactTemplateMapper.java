package com.anime.battle.mapper;

import com.anime.battle.entity.ArtifactTemplatePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ArtifactTemplateMapper {
    List<ArtifactTemplatePO> selectAll();
    ArtifactTemplatePO selectById(@Param("id") Long id);
    ArtifactTemplatePO selectByCode(@Param("code") String code);
}
