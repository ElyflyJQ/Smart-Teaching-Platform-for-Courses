package com.courseplatform.module.judge.service;

import com.courseplatform.module.judge.runner.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;

@Service
@Profile("!shell")
public class LocalJudge {
    public record Sample(String input, String expected) {}
    private final JdbcTemplate db;
    private final Executor executor;
    private final CodeRunner runner;

    // Only server-defined programs may run on a host without a sandbox.
    public static final List<String> PROGRAMS = List.of(
        "#include <cstdio>\nint main() {\n    int a, b;\n    if (scanf(\"%d%d\", &a, &b) != 2) return 1;\n    printf(\"%lld\\n\", (long long)a + b);\n}",
        "#include <cstdio>\nint main() {\n    printf(\"0\\n\");\n}"
    );

    public LocalJudge(JdbcTemplate db, @Qualifier("judgeExecutor") Executor executor,
                      @Value("${D_DEMO_COMPILER:}") String compiler, @Value("${D_CONTAINER:false}") boolean isolated) throws java.io.IOException {
        this.db = db;
        this.executor = executor;
        runner = isolated ? new ContainerRunner() : compiler.isBlank() ? null : new CppRunner(Path.of(compiler));
    }

    public boolean enabled() { return runner != null; }

    public boolean isolated() { return runner instanceof ContainerRunner; }

    @org.springframework.context.event.EventListener(org.springframework.boot.context.event.ApplicationReadyEvent.class)
    public void recover() {
        // An ABC-only Flyway target has no D tables yet.
        if (db.queryForObject("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='judge_task'", Integer.class) == 0) return;
        db.update("UPDATE judge_task SET status='FAILED',verdict='ERROR',result_text='服务已重启，请重新提交' WHERE status IN ('RUNNING','PENDING')");
    }

    public void enqueue(long id, String source, List<Sample> cases) {
        try {
            executor.execute(() -> {
                try {
                    finish(id,"RUNNING",null,"正在运行");
                    int passed = 0;
                    for (Sample c : cases) {
                        var result = runner.execute(source,c.input,c.expected);
                        if (result.verdict() != CodeRunner.Verdict.AC) {
                            String message = result.verdict()==CodeRunner.Verdict.CE ? result.output() :
                                    "未通过第 " + (passed+1) + " 组，共 " + cases.size() + " 组";
                            finish(id,"FAILED",result.verdict().name(),message);
                            return;
                        }
                        passed++;
                    }
                    finish(id,"SUCCESS","AC","通过 " + passed + " / " + cases.size() + " 组");
                } catch (Exception ex) {
                    if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
                    finish(id,"FAILED","ERROR","执行环境异常，请联系教师");
                }
            });
        } catch (RejectedExecutionException e) {
            finish(id,"FAILED","BUSY","任务队列已满，请稍后重试");
        }
    }

    private void finish(long id,String status,String verdict,String message) {
        db.update("UPDATE judge_task SET status=?,verdict=?,result_text=? WHERE submission_id=?",status,verdict,message,id);
    }
}
