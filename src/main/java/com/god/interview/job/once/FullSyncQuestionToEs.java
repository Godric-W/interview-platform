package com.god.interview.job.once;

import cn.hutool.core.collection.CollUtil;
import com.god.interview.esdao.QuestionEsDao;
import com.god.interview.model.dto.question.QuestionEsDTO;
import com.god.interview.model.entity.Question;
import com.god.interview.service.QuestionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

@Component
@Slf4j
public class FullSyncQuestionToEs implements CommandLineRunner {
    @Resource
    private QuestionService questionService;
    @Resource
    private QuestionEsDao questionEsDao;
    @Override
    public void run(String... args) {
        List<Question> questionList = questionService.list();
        if (CollUtil.isEmpty(questionList)) return;
        List<QuestionEsDTO> questionEsDTOList = questionList.stream().map(QuestionEsDTO::objToDto).collect(Collectors.toList());
        final int pagesize = 500;
        int total = questionEsDTOList.size();
        log.info("FullSyncQuestionToEs start total:{}", total);
        for (int i = 0; i < total; i++) {
            int end = Math.min(i + pagesize, total);
            log.info("sync from {} to {}", i, end);
            questionEsDao.saveAll(questionEsDTOList.subList(i, end));
        }
        log.info("FullSyncQuestionToEs end total:{}", total);
    }
}
