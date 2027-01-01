package com.courseplatform.module.exam.service;

import com.courseplatform.module.exam.dto.ExamAnalysisResponse;
import com.courseplatform.module.exam.dto.ExamCreateRequest;
import com.courseplatform.module.exam.dto.ExamDetailResponse;
import com.courseplatform.module.exam.dto.ExamListItemResponse;
import com.courseplatform.module.exam.dto.ExamResultResponse;
import com.courseplatform.module.exam.dto.ExamSubmitRequest;
import com.courseplatform.module.exam.dto.ExamUpdateRequest;
import com.courseplatform.module.exam.dto.GradeRequest;
import com.courseplatform.module.exam.dto.StudentExamDetailResponse;
import com.courseplatform.module.exam.dto.StudentExamListItemResponse;
import com.courseplatform.module.exam.dto.SubmissionDetailResponse;
import com.courseplatform.module.exam.dto.SubmissionListItemResponse;

import java.util.List;

/**
 * 考试管理业务服务（成员 C）。
 *
 * <p>教师端：考试的增删改查、试卷组卷、交卷列表、主观题批阅、结果分析。
 * 学生端：查看自己班级的考试、作答交卷（客观题自动判分）、查看自己的成绩。
 * 教师只能操作自己创建的考试，管理员可操作全部考试；学生只能参加关联班级包含自己所在班级的考试。
 * 跨模块数据只通过 UserAccountFacade、ClassQueryFacade、QuestionQueryFacade、CourseQueryFacade 获取。</p>
 */
public interface ExamService {

    // ==================== 教师端 ====================

    /** 教师查看本人创建的考试，管理员查看全部考试；可按课程名称、状态和名称关键词过滤。 */
    List<ExamListItemResponse> listExams(Long teacherId, String courseName, String status, String keyword,
            String operatorRole);

    /** 新建考试并组卷。 */
    ExamDetailResponse createExam(Long teacherId, ExamCreateRequest request, String operatorRole);

    /** 考试详情（含班级、题目与分值、答案）。 */
    ExamDetailResponse getExam(Long teacherId, Long examId, String operatorRole);

    /** 编辑考试；只有未开始且无人交卷的考试可编辑，关联班级和试题整体替换。 */
    ExamDetailResponse updateExam(Long teacherId, Long examId, ExamUpdateRequest request, String operatorRole);

    /** 删除考试；只有未开始且无人交卷的考试可删除。 */
    void deleteExam(Long teacherId, Long examId, String operatorRole);

    /** 某场考试的交卷列表（按交卷时间升序）。 */
    List<SubmissionListItemResponse> listSubmissions(Long teacherId, Long examId, String operatorRole);

    /** 某份交卷的作答详情，供批阅。 */
    SubmissionDetailResponse getSubmission(Long teacherId, Long submissionId, String operatorRole);

    /** 批阅主观题并给分；所有主观题都有分数后交卷状态变为已出分。 */
    SubmissionDetailResponse gradeSubmission(Long teacherId, Long submissionId, GradeRequest request,
            String operatorRole);

    /** 考试结果分析：平均分、最高最低分、及格率、分数段分布、单题统计。 */
    ExamAnalysisResponse getAnalysis(Long teacherId, Long examId, String operatorRole);

    // ==================== 学生端 ====================

    /** 我能参加的考试列表（我所在班级关联的考试），带上我的交卷状态。 */
    List<StudentExamListItemResponse> listStudentExams(Long studentId);

    /** 作答页的考试内容（不含答案）；只有考试进行中且未交卷时可查看。 */
    StudentExamDetailResponse getStudentExam(Long studentId, Long examId);

    /** 交卷：保存作答，客观题自动判分，主观题等待教师批阅；同一场考试只能交一次。 */
    ExamResultResponse submitExam(Long studentId, Long examId, ExamSubmitRequest request);

    /** 查看自己某场考试的成绩与作答详情（客观题答案在整份试卷出分后才返回）。 */
    ExamResultResponse getStudentResult(Long studentId, Long examId);
}
