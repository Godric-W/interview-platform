package com.god.interview.job.once;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.god.interview.esdao.QuestionEsDao;
import com.god.interview.model.dto.question.QuestionEsDTO;
import com.god.interview.model.entity.Question;
import com.god.interview.model.entity.QuestionBankQuestion;
import com.god.interview.service.QuestionBankQuestionService;
import com.god.interview.service.QuestionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

//@Component
@Slf4j
public class FullSyncQuestionToEs implements CommandLineRunner {
    @Resource
    private QuestionService questionService;
    @Resource
    private QuestionEsDao questionEsDao;
    @Resource
    private QuestionBankQuestionService questionBankQuestionService;
    @Override
    public void run(String... args) {
        long total = questionService.count();
        if (total == 0) return;

        // 物理分批大小
        final int pageSize = 500;
        log.info("FullSyncQuestionToEs分批启动，总数: {}", total);

        for (int i = 0; i < total; i += pageSize) {
            // 分页查询题目 (MySQL 层面：limit i, pageSize)
            Page<Question> questionPage = questionService.page(new Page<>(i / pageSize + 1, pageSize));
            List<Question> questionList = questionPage.getRecords();
            if (CollUtil.isEmpty(questionList)) continue;

            // 提取当前批次的题目 ID 集合
            Set<Long> questionIdSet = questionList.stream()
                    .map(Question::getId)
                    .collect(Collectors.toSet());

            // 查询当前这 500 条题目对应的关系
            List<QuestionBankQuestion> relations = questionBankQuestionService.list(
                    Wrappers.lambdaQuery(QuestionBankQuestion.class)
                            .select(QuestionBankQuestion::getQuestionId, QuestionBankQuestion::getQuestionBankId)
                            .in(QuestionBankQuestion::getQuestionId, questionIdSet)
            );

            // 内存分组（当前批次的局部 Map）
            Map<Long, List<Long>> questionIdToBankIdsMap = relations.stream()
                    .collect(Collectors.groupingBy(
                            QuestionBankQuestion::getQuestionId,
                            Collectors.mapping(QuestionBankQuestion::getQuestionBankId, Collectors.toList())
                    ));

            // 5. 组装 DTO
            List<QuestionEsDTO> dtoList = questionList.stream().map(question -> {
                QuestionEsDTO dto = QuestionEsDTO.objToDto(question);
                // 物理保底：防止 null 导致 ES 写入异常
                dto.setQuestionBankIds(questionIdToBankIdsMap.getOrDefault(question.getId(), Collections.emptyList()));
                return dto;
            }).collect(Collectors.toList());

            // 执行 ES 批量写入 (Bulk 操作)
            try {
                questionEsDao.saveAll(dtoList);
                log.info("已完成第 {} 条到 {} 条的同步", i, i + dtoList.size());
            } catch (Exception e) {
                log.error("ES 物理写入失败，起始索引: {}", i, e);
            }
        }
        log.info("全量同步任务结束");
    }
}
