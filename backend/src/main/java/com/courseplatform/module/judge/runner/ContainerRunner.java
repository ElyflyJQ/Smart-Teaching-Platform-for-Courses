package com.courseplatform.module.judge.runner;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** One disposable Linux container per case. No host paths or answer keys enter the container. */
public final class ContainerRunner implements CodeRunner {
    private static final String SCRIPT = """
        src=SOURCE64; data=INPUT64
        printf %s "$src" | base64 -d > main.cpp || exit 90
        printf %s "$data" | base64 -d > input || exit 90
        timeout -k 1 12 g++ -std=c++14 -fmax-errors=2 main.cpp -o main >build 2>&1
        case $? in
          0) ;;
          124|137) exit 41 ;;
          *) head -c 2048 build; exit 42 ;;
        esac
        ulimit -f 64
        timeout -k 1 2 ./main <input >out 2>err
        code=$?
        if [ "$(wc -c <out)" -ge 65536 ] || [ "$code" = 153 ]; then exit 43; fi
        case $code in
          0) head -c 65536 out ;;
          124|137) exit 44 ;;
          *) exit 45 ;;
        esac
        """;

    private static String encode(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Result execute(String source,String input,String expected) throws IOException,InterruptedException {
        String name="course-judge-"+UUID.randomUUID();
        Process p=new ProcessBuilder("docker","run","--pull=never","--rm","-i","--name",name,
                "--network=none","--read-only","--cap-drop=ALL","--security-opt=no-new-privileges",
                "--user=65534:65534","--memory=384m","--memory-swap=384m","--cpus=1","--pids-limit=32",
                "--ulimit","nofile=64:64","--ulimit","fsize=8388608:8388608","--log-driver=none",
                "--tmpfs","/tmp:rw,exec,nosuid,nodev,size=64m,mode=1777","-w","/tmp",
                "gcc:14","bash","-s").redirectError(ProcessBuilder.Redirect.INHERIT).start();
        var output=new java.util.concurrent.FutureTask<byte[]>(()->p.getInputStream().readNBytes(65537));
        var worker=new Thread(output,"judge-output");
        worker.setDaemon(true);
        worker.start();
        try {
            try(var in=p.getOutputStream()){
                in.write(SCRIPT.replace("SOURCE64",encode(source)).replace("INPUT64",encode(input)).getBytes(StandardCharsets.US_ASCII));
            }
            if(!p.waitFor(25,TimeUnit.SECONDS)) throw new IOException("Container timeout");
            String value;
            try { value=new String(output.get(2,TimeUnit.SECONDS),StandardCharsets.UTF_8); }
            catch(java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException e){throw new IOException(e);}
            Verdict verdict=switch(p.exitValue()){
                case 0 -> value.replace("\r\n","\n").stripTrailing().equals(expected.replace("\r\n","\n").stripTrailing())?Verdict.AC:Verdict.WA;
                case 41 -> Verdict.COMPILE_TIMEOUT;
                case 42 -> Verdict.CE;
                case 43 -> Verdict.OUTPUT_LIMIT;
                case 44 -> Verdict.TLE;
                case 45 -> Verdict.RE;
                default -> throw new IOException("Docker exited "+p.exitValue());
            };
            return new Result(verdict,value);
        } finally {
            if(p.isAlive()){
                p.destroyForcibly();
                new ProcessBuilder("docker","rm","-f",name).start().waitFor(4,TimeUnit.SECONDS);
            }
        }
    }
}
