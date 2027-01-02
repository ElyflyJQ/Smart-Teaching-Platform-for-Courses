package com.courseplatform.module.judge.runner;

import java.io.IOException;

public interface CodeRunner {
    enum Verdict { AC, WA, CE, RE, TLE, OUTPUT_LIMIT, COMPILE_TIMEOUT }
    record Result(Verdict verdict, String output) {}
    Result execute(String source, String input, String expected) throws IOException, InterruptedException;
}
