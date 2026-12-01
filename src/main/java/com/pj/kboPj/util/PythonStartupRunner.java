package com.pj.kboPj.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.ServletContextAware;

import javax.annotation.PostConstruct;
import javax.servlet.ServletContext;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * 서버 기동 시 수집 스크립트(선수 기록 · 스코어보드)를 한 번 실행한다.
 * 스크립트 위치는 배포된 웹앱 기준 /resources/python 에서 찾는다 (PC 별 절대경로 의존 제거).
 */
@Component
public class PythonStartupRunner implements ServletContextAware {

    private static final String PYTHON_DIR = "/resources/python";
    private static final String[] PYTHON_SCRIPTS = {
            "playerRecord.py",
            "scoreBoard.py"
    };

    @Value("${KBO_PYTHON:python}")
    private String pythonCommand;

    private ServletContext servletContext;

    @Override
    public void setServletContext(ServletContext servletContext) {
        this.servletContext = servletContext;
    }

    @PostConstruct
    public void runOnStartup() {
        String pythonDir = servletContext.getRealPath(PYTHON_DIR);
        if (pythonDir == null) {
            System.err.println("Python 스크립트 경로를 찾을 수 없어 수집을 건너뜁니다: " + PYTHON_DIR);
            return;
        }

        System.out.println("🔁 서버 기동 시 Python 스크립트 실행 시작");
        for (String script : PYTHON_SCRIPTS) {
            try {
                File scriptFile = new File(pythonDir, script);
                ProcessBuilder pb = new ProcessBuilder(pythonCommand, scriptFile.getAbsolutePath());
                pb.directory(new File(pythonDir));
                pb.environment().put("PYTHONIOENCODING", "utf-8"); // Windows 기본 인코딩(cp949)과 무관하게 한글 로그 유지
                pb.redirectErrorStream(true);
                Process process = pb.start();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        System.out.println("[" + script + "] Python Output: " + line);
                    }
                }

                int exitCode = process.waitFor();
                System.out.println("[" + script + "] Python exited with code: " + exitCode);

                if (exitCode != 0) {
                    System.err.println("[" + script + "] 실행 실패! 종료 코드: " + exitCode);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("[" + script + "] 실행 중 중단됨");
                return;
            } catch (Exception e) {
                System.err.println("[" + script + "] 실행 중 예외 발생:");
                e.printStackTrace();
            }
        }
        System.out.println("✅ Python 스크립트 자동 실행 완료");
    }
}
