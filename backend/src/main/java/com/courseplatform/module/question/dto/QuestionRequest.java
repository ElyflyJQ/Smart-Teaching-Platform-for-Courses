package com.courseplatform.module.question.dto;

import com.courseplatform.module.question.enums.Difficulty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 新建/编辑题目请求（成员 C）。
 *
 * <p>选项与答案的格式随题库所属题型的作答方式变化，具体规则在 Service 校验：
 * 单选答案为选项 key；多选答案为逗号分隔的 key；判断为 T/F；填空与简答为文本。</p>
 *
 * @param bankId     所属题库 ID
 * @param stem       题干
 * @param options    选项列表（单选、多选必填；判断由服务端固定；填空、简答题为空）
 * @param answer     答案
 * @param analysis   解析，可选
 * @param difficulty 难度
 */
public record QuestionRequest(
        @NotNull(message = "请选择题库")
        @Positive(message = "题库 ID 不合法")
        Long bankId,

        @NotBlank(message = "请输入题干")
        @Size(max = 5000, message = "题干长度不能超过5000字")
        String stem,

        List<@Valid QuestionOption> options,

        @NotBlank(message = "请输入答案")
        @Size(max = 5000, message = "答案长度不能超过5000字")
        String answer,

        @Size(max = 5000, message = "解析长度不能超过5000字")
        String analysis,

        @NotNull(message = "请选择难度")
        Difficulty difficulty,
        @Size(max=100) java.util.Set<@NotNull Long> knowledgeIds
) {
}
