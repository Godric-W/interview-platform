package com.god.interview.job.cycle;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.god.interview.annotation.DistributedLock;
import com.god.interview.esdao.QuestionEsDao;
import com.god.interview.mapper.QuestionMapper;
import com.god.interview.model.dto.question.QuestionEsDTO;
import com.god.interview.model.entity.Question;
import com.god.interview.model.entity.QuestionBankQuestion;
import com.god.interview.service.QuestionBankQuestionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@Component
@Slf4j
public class IncSyncQuestionToEs {

    @Resource
    private QuestionMapper questionMapper;
    @Resource
    private QuestionEsDao questionEsDao;
    @Resource
    private QuestionBankQuestionService questionBankQuestionService;

    /**
     * 每分钟执行一次
     */
    @DistributedLock(key = "job:incSync:lock", waitTime = 0, silent = true)
    @Scheduled(fixedRate = 60 * 1000)
    public void run() {
        // 查询近 5 分钟内修改过的数据（包括逻辑删除的数据）
        long FIVE_MINUTES = 5 * 60 * 1000L;
        Date fiveMinutesAgoDate = new Date(System.currentTimeMillis() - FIVE_MINUTES);
        List<Question> questionList = questionMapper.listQuestionWithDelete(fiveMinutesAgoDate);

        if (CollUtil.isEmpty(questionList)) {
            log.info("no inc question");
            return;
        }

        // 提取本批次所有题目 ID，一次性查出题库关联关系
        Set<Long> questionIdSet = questionList.stream()
                .map(Question::getId)
                .collect(Collectors.toSet());

        // 查询这些题目对应的题库关系
        List<QuestionBankQuestion> relations = questionBankQuestionService.list(
                Wrappers.lambdaQuery(QuestionBankQuestion.class)
                        .select(QuestionBankQuestion::getQuestionId, QuestionBankQuestion::getQuestionBankId)
                        .in(QuestionBankQuestion::getQuestionId, questionIdSet)
        );

        // 内存分组：Map<QuestionId, List<BankId>>
        Map<Long, List<Long>> questionIdToBankIdsMap = relations.stream()
                .collect(Collectors.groupingBy(
                        QuestionBankQuestion::getQuestionId,
                        Collectors.mapping(QuestionBankQuestion::getQuestionBankId, Collectors.toList())
                ));

        // 转化为 DTO 列表
        List<QuestionEsDTO> questionEsDTOList = questionList.stream().map(question -> {
            QuestionEsDTO dto = QuestionEsDTO.objToDto(question);
            // 物理优化：使用 Collections.emptyList() 节省内存，防止 NPE
            dto.setQuestionBankIds(questionIdToBankIdsMap.getOrDefault(question.getId(), Collections.emptyList()));
            return dto;
        }).collect(Collectors.toList());

        // 5. 分批同步到 ES
        final int pageSize = 500;
        int total = questionEsDTOList.size();
        log.info("IncSyncQuestionToEs start, total {}", total);

        for (int i = 0; i < total; i += pageSize) {
            int end = Math.min(i + pageSize, total);
            log.info("sync from {} to {}", i, end);
            // saveAll 物理上执行的是 Bulk 批量操作
            questionEsDao.saveAll(questionEsDTOList.subList(i, end));
        }

        log.info("IncSyncQuestionToEs end, total {}", total);
    }
}
