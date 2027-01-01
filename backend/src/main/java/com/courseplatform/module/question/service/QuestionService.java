package com.courseplatform.module.question.service;

import com.courseplatform.common.api.PageResponse;
import com.courseplatform.module.question.dto.BatchDeleteRequest;
import com.courseplatform.module.question.dto.BatchDifficultyRequest;
import com.courseplatform.module.question.dto.BatchMoveRequest;
import com.courseplatform.module.question.dto.BatchResultResponse;
import com.courseplatform.module.question.dto.QuestionBankRequest;
import com.courseplatform.module.question.dto.QuestionBankResponse;
import com.courseplatform.module.question.dto.QuestionRequest;
import com.courseplatform.module.question.dto.QuestionResponse;
import com.courseplatform.module.question.dto.QuestionTypeRequest;
import com.courseplatform.module.question.dto.QuestionTypeResponse;

import java.util.List;

/**
 * 题型和题库管理业务服务（成员 C）。
 *
 * <p>教师传入自己的账号 ID，服务层按 created_by 校验数据归属：教师只能查看和操作
 * 自己创建的题型、题库与题目；管理员可查看并管理全部题型、题库与题目。题库下还有题目、
 * 题目被考试引用时禁止删除。</p>
 */
public interface QuestionService {

    /** 当前操作者有权使用的课程名称（来自课程模块），教师为本人课程，管理员为全部课程。 */
    List<String> listCourses(Long teacherId, String operatorRole);

    /** 题型列表，可按课程名称、关键词过滤；返回题库数与题目数。 */
    List<QuestionTypeResponse> listTypes(Long teacherId, String courseName, String keyword, String operatorRole);

    /** 新建题型，同教师同课程下题型名称不能重复。 */
    QuestionTypeResponse createType(Long teacherId, QuestionTypeRequest request, String operatorRole);

    /** 编辑题型，可修改课程名、名称、作答方式与说明。 */
    QuestionTypeResponse updateType(Long teacherId, Long typeId, QuestionTypeRequest request, String operatorRole);

    /** 删除题型；题型下还有题库时禁止删除。 */
    void deleteType(Long teacherId, Long typeId, String operatorRole);

    /** 题型下属题库列表，返回题目数量。 */
    List<QuestionBankResponse> listBanks(Long teacherId, Long typeId, String operatorRole);

    /** 当前操作者全部题库（可按课程名称过滤），供批量移动和考试组卷的目标题库下拉使用。 */
    List<QuestionBankResponse> listBankOptions(Long teacherId, String courseName, String operatorRole);

    /** 在指定题型下新建题库，同题型下题库名称不能重复。 */
    QuestionBankResponse createBank(Long teacherId, Long typeId, QuestionBankRequest request, String operatorRole);

    /** 编辑题库。 */
    QuestionBankResponse updateBank(Long teacherId, Long bankId, QuestionBankRequest request, String operatorRole);

    /** 删除题库；题库下还有题目时禁止删除。 */
    void deleteBank(Long teacherId, Long bankId, String operatorRole);

    /** 题目分页列表，可按题库、难度、题干关键词过滤。 */
    PageResponse<QuestionResponse> listQuestions(Long teacherId, Long bankId, String difficulty, String keyword,
            long page, long size, String operatorRole);

    /** 题目详情（含答案与解析）。 */
    QuestionResponse getQuestion(Long teacherId, Long questionId, String operatorRole);

    /** 新建题目，选项与答案格式按题型作答方式校验并规范化。 */
    QuestionResponse createQuestion(Long teacherId, QuestionRequest request, String operatorRole);

    /** 编辑题目。 */
    QuestionResponse updateQuestion(Long teacherId, Long questionId, QuestionRequest request, String operatorRole);

    /** 删除题目；已被考试引用时禁止删除。 */
    void deleteQuestion(Long teacherId, Long questionId, String operatorRole);

    /** 批量删除题目（全有或全无）；任一题目已被考试引用时整体失败。 */
    BatchResultResponse batchDelete(Long teacherId, BatchDeleteRequest request, String operatorRole);

    /** 批量移动题目到目标题库；只能移动到本人名下且作答方式相同的题库。 */
    BatchResultResponse batchMove(Long teacherId, BatchMoveRequest request, String operatorRole);

    /** 批量修改题目难度。 */
    BatchResultResponse batchDifficulty(Long teacherId, BatchDifficultyRequest request, String operatorRole);
}
