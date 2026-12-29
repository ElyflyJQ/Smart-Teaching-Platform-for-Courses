package com.courseplatform.module.schoolclass.service.impl;

import com.courseplatform.module.schoolclass.dto.StudentImportItem;
import com.courseplatform.module.schoolclass.mapper.ClassStudentMapper;
import com.courseplatform.module.user.api.CreatedStudentAccount;
import com.courseplatform.module.user.api.UserAccountFacade;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 批量导入的单行事务写入器（成员 A）。
 *
 * <p>独立 Bean 保证每次调用经过 Spring 代理获得 REQUIRES_NEW 事务：
 * “创建学生账号 + 写入班级关系”要么同时成功，要么该行同时回滚，且不影响其它已成功行。</p>
 */
@Service
@Profile("!shell")
public class StudentImportRowService {

    private final UserAccountFacade userAccountFacade;
    private final ClassStudentMapper classStudentMapper;

    public StudentImportRowService(UserAccountFacade userAccountFacade, ClassStudentMapper classStudentMapper) {
        this.userAccountFacade = userAccountFacade;
        this.classStudentMapper = classStudentMapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CreatedStudentAccount importOne(Long classId, StudentImportItem item) {
        CreatedStudentAccount account = userAccountFacade.createStudentAccount(item.studentNo(), item.realName());
        int inserted = classStudentMapper.insertMembership(classId, account.id());
        if (inserted != 1) {
            throw new IllegalStateException("写入班级成员关系失败");
        }
        return account;
    }
}

