package com.courseplatform.module.judge.runner;

import java.io.IOException;
import java.nio.file.*;
import java.util.Comparator;
import java.util.concurrent.TimeUnit;

/** Only for trusted local fixtures. No network binding or Spring bean. */
public final class CppRunner implements CodeRunner {
    private final Path compiler;

    public CppRunner(Path compiler) throws IOException {
        this.compiler = compiler.toRealPath();
    }

    @Override
    public synchronized Result execute(String source, String input, String expected)
            throws IOException, InterruptedException {
        Path dir = Files.createTempDirectory("judge-");
        try {
            Files.writeString(dir.resolve("main.cpp"), source);
            Files.writeString(dir.resolve("input"), input);
            Result build = run(dir, true, compiler.toString(), "-std=c++14", "main.cpp", "-o", "main.exe");
            if (build.verdict() != Verdict.AC) return build;
            Result result = run(dir, false, dir.resolve("main.exe").toString());
            if (result.verdict() != Verdict.AC) return result;
            return normalize(expected).equals(normalize(result.output()))
                    ? result : new Result(Verdict.WA, result.output());
        } finally {
            try (var paths = Files.walk(dir)) {
                for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) {
                    // Windows may briefly retain handles after process exit.
                    for (int attempt = 0; ; attempt++) {
                        try {
                            Files.deleteIfExists(p);
                            break;
                        } catch (FileSystemException ex) {
                            if (attempt == 20) throw ex;
                            Thread.sleep(50);
                        }
                    }
                }
            }
        }
    }

    private static String normalize(String text) {
        return text.replace("\r\n", "\n").stripTrailing();
    }

    private Result run(Path dir, boolean compile, String... args) throws IOException, InterruptedException {
        Path out = dir.resolve("stdout");
        Path err = dir.resolve("stderr");
        var builder = new ProcessBuilder(args).directory(dir.toFile())
                .redirectInput(dir.resolve("input").toFile())
                .redirectOutput(out.toFile()).redirectError(err.toFile());
        builder.environment().clear();
        builder.environment().put("SystemRoot", System.getenv("SystemRoot"));
        builder.environment().put("PATH", compiler.getParent() + ";" + System.getenv("SystemRoot") + "\\System32");
        builder.environment().put("TEMP", dir.toString());
        builder.environment().put("TMP", dir.toString());
        Process process = builder.start();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(compile ? 20 : 2);
        try {
            while (true) {
                boolean done = process.waitFor(10, TimeUnit.MILLISECONDS);
                if (Files.size(out) + Files.size(err) > 65536) return new Result(Verdict.OUTPUT_LIMIT, "");
                if (done) break;
                if (System.nanoTime() >= deadline)
                    return new Result(compile ? Verdict.COMPILE_TIMEOUT : Verdict.TLE, "");
            }
            if (process.exitValue() != 0)
                return new Result(compile ? Verdict.CE : Verdict.RE, new String(Files.readAllBytes(err), java.nio.charset.StandardCharsets.UTF_8));
            return new Result(Verdict.AC, new String(Files.readAllBytes(out), java.nio.charset.StandardCharsets.UTF_8));
        } finally {
            if (process.isAlive()) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly().waitFor();
            }
        }
    }
}
