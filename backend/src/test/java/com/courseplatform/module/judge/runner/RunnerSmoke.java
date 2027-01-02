package com.courseplatform.module.judge.runner;

import java.nio.file.Path;
import static com.courseplatform.module.judge.runner.CodeRunner.Verdict.*;

public class RunnerSmoke {
    public static void main(String[] args) throws Exception {
        CodeRunner runner = "--container".equals(args[0]) ? new ContainerRunner() : new CppRunner(Path.of(args[0]));
        String sum = "#include <cstdio>\nint main(){int a,b;scanf(\"%d%d\",&a,&b);printf(\"%d\",a+b);}";
        String[] programs = {sum, sum, "invalid", "int main(){return 1;}", "int main(){for(;;){}}",
                "#include <cstdio>\nint main(){for(int i=0;i<70000;i++)putchar('a');}"};
        var expected = new CodeRunner.Verdict[]{AC, WA, CE, RE, TLE, OUTPUT_LIMIT};
        for (int i = 0; i < programs.length; i++) {
            var result = runner.execute(programs[i], "3 5", i == 1 ? "9" : "8\n");
            System.out.println(result.verdict());
            if (result.verdict() != expected[i]) throw new AssertionError(result);
        }
    }
}
