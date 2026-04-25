package com.god.interview.mapper;

import com.god.interview.model.entity.Question;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.Date;
import java.util.List;

/**
* @author user
* @description 针对表【question(题目)】的数据库操作Mapper
* @createDate 2026-04-23 15:43:20
* @Entity com.god.interview.model.entity.Question
*/
public interface QuestionMapper extends BaseMapper<Question> {
    @Select("select * from question where updateTime >= #{minUpdateTime}")
    List<Question> listQuestionWithDelete(Date minUpdateTime);
}